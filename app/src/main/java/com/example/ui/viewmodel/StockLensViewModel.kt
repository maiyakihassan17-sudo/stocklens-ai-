package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.StockLensAiService
import com.example.ai.StockLensLiveVoiceService
import com.example.ai.VoiceSystemBridge
import com.example.ai.VoiceUiState
import com.example.data.StockLensRepository
import com.example.data.local.AuditLogEntity
import com.example.data.local.BranchEntity
import com.example.data.local.BusinessEntity
import com.example.data.local.CreditCustomerEntity
import com.example.data.local.CreditTransactionEntity
import com.example.data.local.IntakeRecordEntity
import com.example.data.local.LocalSubscriptionStore
import com.example.data.local.SeedData
import com.example.data.local.SkuEntity
import com.example.data.local.StockLedgerEntity
import com.example.data.model.AiOperationState
import com.example.data.model.BillingCycle
import com.example.data.model.BuyerChatMessage
import com.example.data.model.BuyerShopConfig
import com.example.data.model.CaptionLanguage
import com.example.data.model.ComingSoonFeature
import com.example.data.model.ComplianceStatus
import com.example.data.model.CountingMode
import com.example.data.model.IndustryTemplate
import com.example.data.model.LedgerEventType
import com.example.data.model.ManagerPermissions
import com.example.data.model.OcrEvidenceEntry
import com.example.data.model.PaymentMethod
import com.example.data.model.PlanCheckoutMethod
import com.example.data.model.PlanEntitlements
import com.example.data.model.StockCountAiResult
import com.example.data.model.StoreDepartment
import com.example.data.model.SubscriptionPlanId
import com.example.data.model.SubscriptionUiState
import com.example.data.model.SupplierAiEvaluation
import com.example.data.model.SupplierReliabilitySummary
import com.example.data.model.SupplierTier
import com.example.data.model.UserRole
import com.example.data.model.VerticalPack
import com.example.data.model.WaybillOcrResult
import com.example.util.BitmapHelper
import com.example.util.ComplianceValidator
import com.example.util.DeviceTelemetryHelper
import com.example.util.NairaFormatter
import com.example.util.OwnerPinManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

private const val TAG = "StockLensViewModel"

enum class OwnerPinDialogMode {
    CREATE_BEFORE_STAFF_LOCK,
    UNLOCK_OWNER,
    CHANGE_PIN
}

data class OwnerPinDialogState(
    val mode: OwnerPinDialogMode,
    val pendingTargetRole: UserRole? = null,
    val errorMessage: String? = null
)

data class DashboardMetrics(
    val totalStockValueNaira: Double = 0.0,
    val todaySalesAndCollectionsNaira: Double = 0.0,
    val todayTotalSalesNaira: Double = 0.0,
    val todayRepaymentsNaira: Double = 0.0,
    val todayCreditIssuedNaira: Double = 0.0,
    val activeVarianceCount: Int = 0,
    val varianceValueAtRiskNaira: Double = 0.0,
    val varianceRatePercent: Double = 0.0,
    val overdueCreditNaira: Double = 0.0,
    val overdueCreditCount: Int = 0,
    val trustExceptionsCount: Int = 0,
    val lowVisibilityAuditsCount: Int = 0,
    val alertsCount: Int = 0,
    val lowStockSkus: List<SkuEntity> = emptyList(),
    val varianceSkus: List<SkuEntity> = emptyList(),
    val costJumpSkus: List<SkuEntity> = emptyList(),
    val quarantinedCount: Int = 0
)

data class SyncStatusState(
    val isOnline: Boolean = true,
    val simulatedOffline: Boolean = false,
    val pendingCount: Int = 0,
    val lastSyncedAtMs: Long? = null
) {
    val effectiveOnline: Boolean get() = isOnline && !simulatedOffline
}

@OptIn(ExperimentalCoroutinesApi::class)
class StockLensViewModel(
    private val repository: StockLensRepository,
    private val aiService: StockLensAiService,
    private val voiceService: StockLensLiveVoiceService,
    private val appContext: Context,
    val currentUserId: String,
    val ownerDisplayName: String,
    val ownerEmail: String
) : ViewModel() {

    private val _userRole = MutableStateFlow(UserRole.OWNER)
    val userRole: StateFlow<UserRole> = _userRole.asStateFlow()

    // Multi-business & branch registry
    val businesses: StateFlow<List<BusinessEntity>> = repository.observeBusinesses()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allBranches: StateFlow<List<BranchEntity>> = repository.observeAllBranches()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeBusinessId = MutableStateFlow(SeedData.BIZ_BUILDING)
    val activeBusinessId: StateFlow<String> = _activeBusinessId.asStateFlow()

    private val _activeBranchId = MutableStateFlow(SeedData.BR_ORILE)
    val activeBranchId: StateFlow<String> = _activeBranchId.asStateFlow()

    private val activeWorkspace: StateFlow<Pair<String, String>> = combine(
        _activeBusinessId,
        _activeBranchId
    ) { bizId, brId -> bizId to brId }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SeedData.BIZ_BUILDING to SeedData.BR_ORILE)

    val activeBusiness: StateFlow<BusinessEntity?> = combine(businesses, _activeBusinessId) { list, id ->
        list.firstOrNull { it.id == id } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeBranch: StateFlow<BranchEntity?> = combine(allBranches, _activeBranchId, _activeBusinessId) { list, brId, bizId ->
        list.firstOrNull { it.id == brId && it.businessId == bizId }
            ?: list.firstOrNull { it.businessId == bizId }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeVerticalPack: StateFlow<VerticalPack> = activeBusiness
        .map { biz -> biz?.let { VerticalPack.fromId(it.verticalPackId) } ?: VerticalPack.CEMENT_BUILDING }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), VerticalPack.CEMENT_BUILDING)

    private val _selectedTemplate = MutableStateFlow(IndustryTemplate.BUILDING_MATERIALS)
    val selectedTemplate: StateFlow<IndustryTemplate> = _selectedTemplate.asStateFlow()

    // Scoped Owner PIN Manager (isolated strictly per userId + businessId)
    private val ownerPinManager = OwnerPinManager(appContext)
    private val _hasOwnerPin = MutableStateFlow(ownerPinManager.hasPin(currentUserId, SeedData.BIZ_BUILDING))
    val hasOwnerPin: StateFlow<Boolean> = _hasOwnerPin.asStateFlow()

    private val _ownerPinDialog = MutableStateFlow<OwnerPinDialogState?>(null)
    val ownerPinDialog: StateFlow<OwnerPinDialogState?> = _ownerPinDialog.asStateFlow()

    private val _simulatedOffline = MutableStateFlow(false)
    private val _lastSyncedAtMs = MutableStateFlow<Long?>(null)
    val lastSyncedAtMs: StateFlow<Long?> = _lastSyncedAtMs.asStateFlow()

    private val _networkOnline = DeviceTelemetryHelper.observeNetworkConnectivity(appContext)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    private val pendingSyncCount: StateFlow<Int> = activeWorkspace
        .flatMapLatest { (bizId, brId) -> repository.observePendingSyncCount(bizId, brId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val syncStatus: StateFlow<SyncStatusState> = combine(
        _networkOnline,
        _simulatedOffline,
        pendingSyncCount,
        _lastSyncedAtMs
    ) { online, simOffline, pending, lastSync ->
        SyncStatusState(
            isOnline = online,
            simulatedOffline = simOffline,
            pendingCount = pending,
            lastSyncedAtMs = lastSync
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SyncStatusState())

    // Per-workspace isolated in-memory caches (zero cross-tenant leakage)
    private val permissionsByBusiness = mutableMapOf<String, ManagerPermissions>()
    private val _managerPermissions = MutableStateFlow(ManagerPermissions())
    val managerPermissions: StateFlow<ManagerPermissions> = _managerPermissions.asStateFlow()

    private val buyerConfigByWorkspace = mutableMapOf<String, BuyerShopConfig>()
    private val _buyerShopConfig = MutableStateFlow(BuyerShopConfig())
    val buyerShopConfig: StateFlow<BuyerShopConfig> = _buyerShopConfig.asStateFlow()

    private val buyerChatByWorkspace = mutableMapOf<String, List<BuyerChatMessage>>()
    private val _buyerChatMessages = MutableStateFlow<List<BuyerChatMessage>>(emptyList())
    val buyerChatMessages: StateFlow<List<BuyerChatMessage>> = _buyerChatMessages.asStateFlow()

    private val ocrHistoryByWorkspace = mutableMapOf<String, List<OcrEvidenceEntry>>()
    private val _ocrEvidenceHistory = MutableStateFlow<List<OcrEvidenceEntry>>(emptyList())
    val ocrEvidenceHistory: StateFlow<List<OcrEvidenceEntry>> = _ocrEvidenceHistory.asStateFlow()

    private fun workspaceKey(bizId: String = _activeBusinessId.value, brId: String = _activeBranchId.value): String =
        "$bizId::$brId"

    // Strictly partitioned workspace data streams
    val skus: StateFlow<List<SkuEntity>> = activeWorkspace
        .flatMapLatest { (bizId, brId) -> repository.observeSkus(bizId, brId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs: StateFlow<List<AuditLogEntity>> = activeWorkspace
        .flatMapLatest { (bizId, brId) -> repository.observeAuditLogs(bizId, brId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ledgerEntries: StateFlow<List<StockLedgerEntity>> = activeWorkspace
        .flatMapLatest { (bizId, brId) -> repository.observeLedger(bizId, brId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val intakeRecords: StateFlow<List<IntakeRecordEntity>> = activeWorkspace
        .flatMapLatest { (bizId, brId) -> repository.observeIntakeRecords(bizId, brId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val creditCustomers: StateFlow<List<CreditCustomerEntity>> = activeWorkspace
        .flatMapLatest { (bizId, brId) -> repository.observeCreditCustomers(bizId, brId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val creditTransactions: StateFlow<List<CreditTransactionEntity>> = activeWorkspace
        .flatMapLatest { (bizId, brId) -> repository.observeCreditTransactions(bizId, brId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        skus,
        ledgerEntries,
        intakeRecords,
        creditTransactions,
        creditCustomers
    ) { skuList, ledgerList, intakeList, creditTxList, customerList ->
        val todayStartMs = startOfLocalDayMs()
        val overdueThresholdDays = 14

        val totalStockVal = skuList.sumOf { it.currentBookStock * it.costPriceNaira }
        val todaySalesEntries = ledgerList
            .filter { it.eventType == LedgerEventType.SALE.name && it.timestampMs >= todayStartMs }
        val immediateSalesToday = todaySalesEntries
            .filter { !it.note.startsWith("On-Credit", ignoreCase = true) }
            .sumOf { abs(it.deltaUnits) * it.unitValueNaira }
        val creditIssuedToday = todaySalesEntries
            .filter { it.note.startsWith("On-Credit", ignoreCase = true) }
            .sumOf { abs(it.deltaUnits) * it.unitValueNaira }
        val repaymentsToday = creditTxList
            .filter { it.type == "REPAYMENT" && it.timestampMs >= todayStartMs }
            .sumOf { it.amountNaira }

        val varianceSkus = skuList.filter { it.lastVerifiedCount != it.currentBookStock }
        val varianceAtRisk = varianceSkus.sumOf {
            abs(it.lastVerifiedCount - it.currentBookStock) * it.costPriceNaira
        }
        val varianceRate = if (skuList.isNotEmpty()) {
            (varianceSkus.size * 100.0) / skuList.size
        } else 0.0

        val overdueCustomers = customerList.filter {
            it.outstandingBalanceNaira > 0.0 &&
                NairaFormatter.daysBetween(it.oldestInvoiceTimestampMs) >= overdueThresholdDays
        }
        val overdueNaira = overdueCustomers.sumOf { it.outstandingBalanceNaira }

        val lowStock = skuList.filter { it.currentBookStock <= it.reorderPoint }
        val costJumps = skuList.filter { it.costPriceNaira > it.previousCostPriceNaira * 1.03 }
        val quarantined = intakeList.count { it.complianceStatus == ComplianceStatus.QUARANTINED.name }
        val nearExpirySkus = skuList.count {
            !it.expiryDateIso.isNullOrBlank() && ComplianceValidator.isNearExpiry(it.expiryDateIso)
        }
        val trustExceptions = varianceSkus.size + quarantined

        DashboardMetrics(
            totalStockValueNaira = totalStockVal,
            todaySalesAndCollectionsNaira = immediateSalesToday + repaymentsToday,
            todayTotalSalesNaira = immediateSalesToday + creditIssuedToday,
            todayRepaymentsNaira = repaymentsToday,
            todayCreditIssuedNaira = creditIssuedToday,
            activeVarianceCount = varianceSkus.size,
            varianceValueAtRiskNaira = varianceAtRisk,
            varianceRatePercent = varianceRate,
            overdueCreditNaira = overdueNaira,
            overdueCreditCount = overdueCustomers.size,
            trustExceptionsCount = trustExceptions,
            lowVisibilityAuditsCount = 0,
            alertsCount = lowStock.size + costJumps.size + quarantined + nearExpirySkus,
            lowStockSkus = lowStock,
            varianceSkus = varianceSkus,
            costJumpSkus = costJumps,
            quarantinedCount = quarantined
        )
    }.combine(auditLogs) { base, audits ->
        val lowVis = audits.count { it.lightingFlag }
        base.copy(
            lowVisibilityAuditsCount = lowVis,
            trustExceptionsCount = base.trustExceptionsCount + lowVis
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardMetrics())

    private fun startOfLocalDayMs(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private val _auditAiState = MutableStateFlow<AiOperationState<StockCountAiResult>>(AiOperationState.Idle)
    val auditAiState: StateFlow<AiOperationState<StockCountAiResult>> = _auditAiState.asStateFlow()

    private val _waybillAiState = MutableStateFlow<AiOperationState<WaybillOcrResult>>(AiOperationState.Idle)
    val waybillAiState: StateFlow<AiOperationState<WaybillOcrResult>> = _waybillAiState.asStateFlow()

    private val _supplierAiEvalState = MutableStateFlow<AiOperationState<SupplierAiEvaluation>>(AiOperationState.Idle)
    val supplierAiEvalState: StateFlow<AiOperationState<SupplierAiEvaluation>> = _supplierAiEvalState.asStateFlow()

    val supplierReliabilities: StateFlow<List<SupplierReliabilitySummary>> = intakeRecords
        .map { records -> computeSupplierReliabilities(records) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val voiceState: StateFlow<VoiceUiState> = voiceService.state

    private val _gpsStamp = MutableStateFlow(IndustryTemplate.BUILDING_MATERIALS.defaultGps to false)
    val gpsStamp: StateFlow<Pair<String, Boolean>> = _gpsStamp.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _buyerChatLoading = MutableStateFlow(false)
    val buyerChatLoading: StateFlow<Boolean> = _buyerChatLoading.asStateFlow()

    private val _lastSaleReceipt = MutableStateFlow<String?>(null)
    val lastSaleReceipt: StateFlow<String?> = _lastSaleReceipt.asStateFlow()

    private val subscriptionStore = LocalSubscriptionStore(appContext, SeedData.BIZ_BUILDING)
    val subscriptionState: StateFlow<SubscriptionUiState> = subscriptionStore.subscriptionState
    val comingSoonFeatures: StateFlow<List<ComingSoonFeature>> = subscriptionStore.comingSoonFeatures

    val planEntitlements: StateFlow<PlanEntitlements> = subscriptionState
        .map { PlanEntitlements.forPlan(it.activePlan) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            PlanEntitlements.forPlan(SubscriptionPlanId.TRIAL)
        )

    val deviceStampId: String = DeviceTelemetryHelper.getDeviceStampId(appContext)

    private val effectiveStaffName: String
        get() = when (_userRole.value) {
            UserRole.OWNER -> ownerDisplayName.ifBlank { UserRole.OWNER.staffName }
            UserRole.MANAGER -> UserRole.MANAGER.staffName
            UserRole.ATTENDANT -> UserRole.ATTENDANT.staffName
        }

    init {
        viewModelScope.launch {
            repository.ensureSeededAndInitialized(ownerDisplayName, ownerEmail)
            _lastSyncedAtMs.value = System.currentTimeMillis()
            refreshGpsStamp()
        }
        startCloudSyncListeners()
        viewModelScope.launch {
            syncStatus
                .map { it.effectiveOnline to it.pendingCount }
                .distinctUntilChanged()
                .collect { (online, pending) ->
                    if (online && pending > 0) {
                        val (bizId, brId) = activeWorkspace.value
                        runCatching { repository.syncPendingQueue(bizId, brId) }
                            .onSuccess { _lastSyncedAtMs.value = System.currentTimeMillis() }
                            .onFailure { Log.w(TAG, "Auto-sync deferred: ${it.message}") }
                    }
                }
        }
    }

    private fun startCloudSyncListeners() {
        viewModelScope.launch {
            repository.observeRemotePermissions()
                .catch { Log.w(TAG, "Permissions listener stopped: ${it.message}") }
                .collect { remotePerms ->
                    repository.updateCachedPermissions(remotePerms)
                    val bizId = _activeBusinessId.value
                    if (bizId == SeedData.BIZ_BUILDING && !permissionsByBusiness.containsKey(bizId)) {
                        permissionsByBusiness[bizId] = remotePerms
                        _managerPermissions.value = remotePerms
                    }
                }
        }
        viewModelScope.launch {
            activeWorkspace
                .flatMapLatest { (bizId, brId) ->
                    repository.observeRemoteSkus(bizId, brId).map { Triple(bizId, brId, it) }
                }
                .catch { Log.w(TAG, "SKU sync listener warning: ${it.message}") }
                .collect { (bizId, brId, items) ->
                    repository.cacheRemoteSkus(bizId, brId, items)
                    _lastSyncedAtMs.value = System.currentTimeMillis()
                }
        }
        viewModelScope.launch {
            activeWorkspace
                .flatMapLatest { (bizId, brId) ->
                    repository.observeRemoteAudits(bizId, brId).map { Triple(bizId, brId, it) }
                }
                .catch { Log.w(TAG, "Audit sync listener warning: ${it.message}") }
                .collect { (bizId, brId, items) -> repository.cacheRemoteAudits(bizId, brId, items) }
        }
        viewModelScope.launch {
            activeWorkspace
                .flatMapLatest { (bizId, brId) ->
                    repository.observeRemoteIntakes(bizId, brId).map { Triple(bizId, brId, it) }
                }
                .catch { Log.w(TAG, "Intake sync listener warning: ${it.message}") }
                .collect { (bizId, brId, items) -> repository.cacheRemoteIntakes(bizId, brId, items) }
        }
        viewModelScope.launch {
            activeWorkspace
                .flatMapLatest { (bizId, brId) ->
                    repository.observeRemoteLedger(bizId, brId).map { Triple(bizId, brId, it) }
                }
                .catch { Log.w(TAG, "Ledger sync listener warning: ${it.message}") }
                .collect { (bizId, brId, items) -> repository.cacheRemoteLedger(bizId, brId, items) }
        }
        viewModelScope.launch {
            activeWorkspace
                .flatMapLatest { (bizId, brId) ->
                    repository.observeRemoteCustomers(bizId, brId).map { Triple(bizId, brId, it) }
                }
                .catch { Log.w(TAG, "Customer sync listener warning: ${it.message}") }
                .collect { (bizId, brId, items) -> repository.cacheRemoteCustomers(bizId, brId, items) }
        }
        viewModelScope.launch {
            activeWorkspace
                .flatMapLatest { (bizId, brId) ->
                    repository.observeRemoteCreditTxs(bizId, brId).map { Triple(bizId, brId, it) }
                }
                .catch { Log.w(TAG, "Credit tx sync listener warning: ${it.message}") }
                .collect { (bizId, brId, items) -> repository.cacheRemoteCreditTxs(bizId, brId, items) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            voiceService.stopSession()
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    // Multi-business & branch switching (zero cross-tenant leakage)
    fun selectWorkspace(businessId: String, branchId: String) {
        val currentBiz = _activeBusinessId.value
        val currentBr = _activeBranchId.value
        if (currentBiz == businessId && currentBr == branchId) return

        val biz = businesses.value.firstOrNull { it.id == businessId }
        val targetBranch = allBranches.value.firstOrNull { it.id == branchId && it.businessId == businessId }
            ?: allBranches.value.firstOrNull { it.businessId == businessId }
        val resolvedBranchId = targetBranch?.id ?: branchId

        // Save current workspace-scoped in-memory states before switching
        val oldKey = workspaceKey(currentBiz, currentBr)
        buyerConfigByWorkspace[oldKey] = _buyerShopConfig.value
        buyerChatByWorkspace[oldKey] = _buyerChatMessages.value
        ocrHistoryByWorkspace[oldKey] = _ocrEvidenceHistory.value
        permissionsByBusiness[currentBiz] = _managerPermissions.value

        // Switch identifiers
        _activeBusinessId.value = businessId
        _activeBranchId.value = resolvedBranchId

        val tpl = biz?.let { IndustryTemplate.fromId(it.templateId) } ?: _selectedTemplate.value
        _selectedTemplate.value = tpl

        // Swap strictly partitioned per-business / per-branch stores
        subscriptionStore.switchBusiness(businessId)
        _hasOwnerPin.value = ownerPinManager.hasPin(currentUserId, businessId)
        _managerPermissions.value = permissionsByBusiness[businessId] ?: ManagerPermissions(
            updatedByName = ownerDisplayName.ifBlank { UserRole.OWNER.staffName }
        )

        val newKey = workspaceKey(businessId, resolvedBranchId)
        _buyerShopConfig.value = buyerConfigByWorkspace[newKey] ?: BuyerShopConfig()
        _buyerChatMessages.value = buyerChatByWorkspace[newKey] ?: emptyList()
        _ocrEvidenceHistory.value = ocrHistoryByWorkspace[newKey] ?: emptyList()

        // Clear transient AI/receipt states so nothing leaks across tenants
        _auditAiState.value = AiOperationState.Idle
        _waybillAiState.value = AiOperationState.Idle
        _supplierAiEvalState.value = AiOperationState.Idle
        _lastSaleReceipt.value = null

        viewModelScope.launch {
            refreshGpsStamp()
            repository.updateActiveTemplateRemote(tpl.id, syncStatus.value.effectiveOnline)
        }
        val label = listOfNotNull(biz?.name, targetBranch?.name).joinToString(" • ")
        if (label.isNotBlank()) {
            _snackbarMessage.value = "Switched to $label"
        }
    }

    fun selectTemplate(template: IndustryTemplate) {
        val matchedBiz = businesses.value.firstOrNull { it.templateId == template.id }
        if (matchedBiz != null) {
            val matchedBranch = allBranches.value.firstOrNull {
                it.businessId == matchedBiz.id && it.isPrimary
            } ?: allBranches.value.firstOrNull { it.businessId == matchedBiz.id }
            if (matchedBranch != null) {
                selectWorkspace(matchedBiz.id, matchedBranch.id)
                return
            }
        }
        _selectedTemplate.value = template
        _auditAiState.value = AiOperationState.Idle
        _waybillAiState.value = AiOperationState.Idle
        _supplierAiEvalState.value = AiOperationState.Idle
        viewModelScope.launch {
            refreshGpsStamp()
            repository.updateActiveTemplateRemote(template.id, syncStatus.value.effectiveOnline)
        }
    }

    fun createNewBusiness(
        name: String,
        verticalPack: VerticalPack,
        branchName: String,
        areaOrCity: String,
        bulkUnit: String,
        retailUnit: String,
        unitsPerBulk: Int,
        initialOwnerPin: String?
    ): Result<Unit> {
        val entitlements = planEntitlements.value
        val currentBizCount = businesses.value.size
        if (currentBizCount >= entitlements.maxBusinesses &&
            subscriptionState.value.activePlan != SubscriptionPlanId.TRIAL
        ) {
            val msg = "Your ${subscriptionState.value.activePlan.displayName} allows ${entitlements.maxBusinesses} business(es). Upgrade in Plans."
            _snackbarMessage.value = msg
            return Result.failure(IllegalStateException(msg))
        }
        val cleanPin = initialOwnerPin?.trim().orEmpty()
        if (cleanPin.isNotEmpty() && !ownerPinManager.isValidPinFormat(cleanPin)) {
            return Result.failure(IllegalArgumentException("PIN must be 4 to 6 digits (or leave blank to set later)."))
        }
        viewModelScope.launch {
            val (biz, branch) = repository.createBusinessWithPrimaryBranch(
                name = name,
                verticalPack = verticalPack,
                branchName = branchName,
                areaOrCity = areaOrCity,
                bulkUnit = bulkUnit,
                retailUnit = retailUnit,
                unitsPerBulk = unitsPerBulk,
                gpsCoordinates = _gpsStamp.value.first
            )
            if (cleanPin.isNotEmpty()) {
                ownerPinManager.setPin(currentUserId, biz.id, cleanPin)
            }
            selectWorkspace(biz.id, branch.id)
            _snackbarMessage.value = "Created ${biz.name} (${branch.name})"
        }
        return Result.success(Unit)
    }

    fun createNewBranch(
        name: String,
        areaOrCity: String
    ): Result<Unit> {
        val bizId = _activeBusinessId.value
        val bizBranches = allBranches.value.count { it.businessId == bizId }
        val entitlements = planEntitlements.value
        if (bizBranches >= entitlements.maxBranchesPerBusiness &&
            subscriptionState.value.activePlan != SubscriptionPlanId.TRIAL
        ) {
            val msg = "Your ${subscriptionState.value.activePlan.displayName} allows up to ${entitlements.maxBranchesPerBusiness} branch(es) per business."
            _snackbarMessage.value = msg
            return Result.failure(IllegalStateException(msg))
        }
        viewModelScope.launch {
            val branch = repository.createBranch(
                businessId = bizId,
                name = name,
                areaOrCity = areaOrCity,
                gpsCoordinates = _gpsStamp.value.first
            )
            selectWorkspace(bizId, branch.id)
            _snackbarMessage.value = "Branch created: ${branch.name}"
        }
        return Result.success(Unit)
    }

    fun addOcrEvidenceEntry(kind: String, summary: String) {
        val clean = summary.trim().take(240)
        if (clean.isBlank()) return
        val entry = OcrEvidenceEntry(
            id = "ev_${UUID.randomUUID().toString().take(8)}",
            businessId = _activeBusinessId.value,
            branchId = _activeBranchId.value,
            kind = kind,
            summary = clean,
            timestampMs = System.currentTimeMillis()
        )
        val updated = (listOf(entry) + _ocrEvidenceHistory.value).take(25)
        _ocrEvidenceHistory.value = updated
        ocrHistoryByWorkspace[workspaceKey()] = updated
    }

    // Role & Scoped Owner PIN
    fun selectRole(role: UserRole) {
        val current = _userRole.value
        if (role == current) return
        val bizId = _activeBusinessId.value

        if (role == UserRole.OWNER) {
            if (!ownerPinManager.hasPin(currentUserId, bizId)) {
                _snackbarMessage.value = "No Owner PIN configured for this business. Sign out and sign in with Google as Owner."
                return
            }
            _ownerPinDialog.value = OwnerPinDialogState(
                mode = OwnerPinDialogMode.UNLOCK_OWNER,
                pendingTargetRole = UserRole.OWNER
            )
            return
        }

        if (current == UserRole.OWNER && !ownerPinManager.hasPin(currentUserId, bizId)) {
            _ownerPinDialog.value = OwnerPinDialogState(
                mode = OwnerPinDialogMode.CREATE_BEFORE_STAFF_LOCK,
                pendingTargetRole = role
            )
            return
        }

        _userRole.value = role
        _snackbarMessage.value = "Switched to ${role.label} View"
    }

    fun openChangeOwnerPinDialog() {
        if (_userRole.value != UserRole.OWNER) {
            _snackbarMessage.value = "Only Store Owner can set or change the Owner PIN."
            return
        }
        _ownerPinDialog.value = OwnerPinDialogState(mode = OwnerPinDialogMode.CHANGE_PIN)
    }

    fun dismissOwnerPinDialog() {
        _ownerPinDialog.value = null
    }

    fun submitOwnerPin(pin: String, confirmPin: String) {
        val dialog = _ownerPinDialog.value ?: return
        val cleanPin = pin.trim()
        val cleanConfirm = confirmPin.trim()
        val bizId = _activeBusinessId.value

        when (dialog.mode) {
            OwnerPinDialogMode.CREATE_BEFORE_STAFF_LOCK,
            OwnerPinDialogMode.CHANGE_PIN -> {
                if (!ownerPinManager.isValidPinFormat(cleanPin)) {
                    _ownerPinDialog.value = dialog.copy(
                        errorMessage = "Enter a 4 to 6 digit numeric PIN."
                    )
                    return
                }
                if (cleanPin != cleanConfirm) {
                    _ownerPinDialog.value = dialog.copy(
                        errorMessage = "PIN entries do not match."
                    )
                    return
                }
                ownerPinManager.setPin(currentUserId, bizId, cleanPin)
                _hasOwnerPin.value = true
                _ownerPinDialog.value = null
                val targetRole = dialog.pendingTargetRole
                if (dialog.mode == OwnerPinDialogMode.CREATE_BEFORE_STAFF_LOCK && targetRole != null) {
                    _userRole.value = targetRole
                    _snackbarMessage.value = "Owner PIN set • Switched to ${targetRole.label} View"
                } else {
                    _snackbarMessage.value = "Owner PIN saved for active business."
                }
            }
            OwnerPinDialogMode.UNLOCK_OWNER -> {
                when (val result = ownerPinManager.verifyPin(currentUserId, bizId, cleanPin)) {
                    OwnerPinManager.VerifyResult.Success -> {
                        _userRole.value = UserRole.OWNER
                        _ownerPinDialog.value = null
                        _snackbarMessage.value = "Owner mode unlocked."
                    }
                    is OwnerPinManager.VerifyResult.Invalid -> {
                        _ownerPinDialog.value = dialog.copy(
                            errorMessage = "Incorrect PIN (${result.attemptsRemaining} attempt(s) left)."
                        )
                    }
                    is OwnerPinManager.VerifyResult.LockedOut -> {
                        _ownerPinDialog.value = dialog.copy(
                            errorMessage = "Too many attempts. Try again in ${result.secondsRemaining}s."
                        )
                    }
                    OwnerPinManager.VerifyResult.NotConfigured -> {
                        _ownerPinDialog.value = dialog.copy(
                            errorMessage = "No Owner PIN found for this business."
                        )
                    }
                }
            }
        }
    }

    fun saveManagerPermissions(permissions: ManagerPermissions) {
        if (_userRole.value != UserRole.OWNER) {
            _snackbarMessage.value = "Only Owner View can change Manager access."
            return
        }
        val bizId = _activeBusinessId.value
        permissionsByBusiness[bizId] = permissions
        _managerPermissions.value = permissions
        viewModelScope.launch {
            val res = repository.saveManagerPermissions(permissions, syncStatus.value.effectiveOnline)
            res.onSuccess {
                _snackbarMessage.value = "Manager access settings saved."
            }.onFailure { err ->
                _snackbarMessage.value = err.message ?: "Saved locally; cloud sync pending."
            }
        }
    }

    fun toggleSimulatedOffline() {
        val next = !_simulatedOffline.value
        _simulatedOffline.value = next
        _snackbarMessage.value = if (next) {
            "Offline mode active — entries queue safely on device"
        } else {
            "Online sync restored"
        }
    }

    fun syncPendingNow() {
        if (!syncStatus.value.effectiveOnline) {
            _snackbarMessage.value = "Still offline — pending entries are safe on device."
            return
        }
        val (bizId, brId) = activeWorkspace.value
        viewModelScope.launch {
            runCatching { repository.syncPendingQueue(bizId, brId) }
                .onSuccess {
                    _lastSyncedAtMs.value = System.currentTimeMillis()
                    _snackbarMessage.value = "All local entries synced to cloud."
                }
                .onFailure { _snackbarMessage.value = it.message ?: "Sync failed; will retry automatically." }
        }
    }

    fun resetDemoData() {
        if (_userRole.value != UserRole.OWNER) {
            _snackbarMessage.value = "Only Store Owner can reset store demo data."
            return
        }
        viewModelScope.launch {
            repository.resetDemoData(syncStatus.value.effectiveOnline)
            subscriptionStore.resetToDefaults()
            buyerConfigByWorkspace.clear()
            buyerChatByWorkspace.clear()
            ocrHistoryByWorkspace.clear()
            permissionsByBusiness.clear()
            _activeBusinessId.value = SeedData.BIZ_BUILDING
            _activeBranchId.value = SeedData.BR_ORILE
            _selectedTemplate.value = IndustryTemplate.BUILDING_MATERIALS
            subscriptionStore.switchBusiness(SeedData.BIZ_BUILDING)
            _auditAiState.value = AiOperationState.Idle
            _waybillAiState.value = AiOperationState.Idle
            _supplierAiEvalState.value = AiOperationState.Idle
            _lastSyncedAtMs.value = System.currentTimeMillis()
            _snackbarMessage.value = "Store demo data restored."
        }
    }

    fun setBillingCycle(cycle: BillingCycle) {
        subscriptionStore.setBillingCycle(cycle)
    }

    fun activatePlan(planId: SubscriptionPlanId, method: PlanCheckoutMethod) {
        if (_userRole.value != UserRole.OWNER) {
            _snackbarMessage.value = "Only Store Owner can activate or change plans."
            return
        }
        subscriptionStore.activatePlan(planId, method)
        _snackbarMessage.value = "${planId.displayName} activated via ${method.label}."
    }

    fun toggleFeatureNotifyMe(featureId: String) {
        val updated = subscriptionStore.toggleFeatureNotifyMe(featureId) ?: return
        _snackbarMessage.value = if (updated.notifiedByUser) {
            "Noted! We will notify you when ${updated.title} launches (${updated.voteCount} votes)."
        } else {
            "Notification preference updated for ${updated.title}."
        }
    }

    fun submitQuickReceiveStock(
        sku: SkuEntity,
        quantityAdded: Int,
        unitCostNaira: Double,
        supplierName: String,
        applyRecommendedSellPrice: Boolean
    ) {
        val role = _userRole.value
        val allowed = role == UserRole.OWNER ||
            (role == UserRole.MANAGER && managerPermissions.value.allowIntakeOcr)
        if (!allowed) {
            _snackbarMessage.value = "Owner permission required to receive stock."
            return
        }
        val safeQty = quantityAdded.coerceAtLeast(1)
        val safeCost = unitCostNaira.coerceAtLeast(1.0)
        val (bizId, brId) = activeWorkspace.value
        viewModelScope.launch {
            val res = repository.submitIntake(
                businessId = bizId,
                branchId = brId,
                templateId = _selectedTemplate.value.id,
                supplierName = supplierName.ifBlank { "Direct Depot Delivery" },
                waybillNumber = "RCV-${(System.currentTimeMillis() % 100000)}",
                matchedSkuId = sku.id,
                itemDescription = sku.name,
                quantityAdded = safeQty,
                orderedQuantity = safeQty,
                deliveredOnTime = true,
                deliveryHours = 12,
                invoiceMatched = true,
                unitCostNaira = safeCost,
                batchNumber = "RCV-${(System.currentTimeMillis() % 10000)}",
                expiryDateIso = sku.expiryDateIso.orEmpty(),
                nafdacNumber = "",
                sonStandard = "",
                complianceStatus = ComplianceStatus.CLEARED,
                complianceNotes = "Quick stock receipt from ledger",
                nearExpiryFlag = false,
                applyRecommendedSellPrice = applyRecommendedSellPrice,
                role = _userRole.value,
                staffDisplayName = effectiveStaffName,
                isOnline = syncStatus.value.effectiveOnline
            )
            res.onSuccess {
                _lastSyncedAtMs.value = if (it.synced) System.currentTimeMillis() else _lastSyncedAtMs.value
                _snackbarMessage.value = "Received +$safeQty ${sku.retailUnitName}(s) of ${sku.name}."
            }.onFailure { err ->
                _snackbarMessage.value = err.message ?: "Failed to record stock receipt."
            }
        }
    }

    fun refreshGpsStamp() {
        viewModelScope.launch {
            val fallback = activeBranch.value?.gpsCoordinates ?: _selectedTemplate.value.defaultGps
            _gpsStamp.value = DeviceTelemetryHelper.fetchGpsCoordinatesOrFallback(appContext, fallback)
        }
    }

    fun runStockCountVision(bitmap: Bitmap) {
        if (!syncStatus.value.effectiveOnline) {
            _auditAiState.value = AiOperationState.Error(
                "Offline mode active: enter your manual physical count below."
            )
            return
        }
        val scaled = BitmapHelper.scaleBitmap(bitmap, 1280)
        val pack = activeVerticalPack.value
        val skuNames = skus.value.map { "${it.name} (${it.retailUnitName})" }

        viewModelScope.launch {
            _auditAiState.value = AiOperationState.Loading
            try {
                val (result, modelUsed) = aiService.analyzeStockStack(
                    bitmap = scaled,
                    industryName = pack.displayName,
                    knownSkuNames = skuNames
                )
                _auditAiState.value = AiOperationState.Success(result, modelUsed)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Stock count AI timed out", e)
                _auditAiState.value = AiOperationState.Error(
                    "Analysis timed out. Check network or enter manual count."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Stock count AI failed", e)
                _auditAiState.value = AiOperationState.Error(
                    e.localizedMessage ?: "Vision counting failed."
                )
            }
        }
    }

    fun submitCameraAudit(
        skuId: String,
        aiDetectedCount: Int,
        confirmedPhysicalCount: Int,
        aiExplanation: String,
        confidenceScore: Int,
        lightingFlag: Boolean,
        imageBitmap: Bitmap?,
        fallbackDrawableKey: String?,
        varianceReason: String = "",
        voiceNoteOrEvidence: String = ""
    ) {
        val role = _userRole.value
        val allowed = role == UserRole.OWNER ||
            role == UserRole.ATTENDANT ||
            (role == UserRole.MANAGER && managerPermissions.value.allowCameraAudit)
        if (!allowed) {
            _snackbarMessage.value = "Camera stock audits are restricted by the Store Owner."
            return
        }
        val (bizId, brId) = activeWorkspace.value
        viewModelScope.launch {
            val savedPath = imageBitmap?.let {
                BitmapHelper.saveAuditBitmap(appContext, BitmapHelper.scaleBitmap(it, 800), "audit")
            }
            val imageRef = savedPath ?: fallbackDrawableKey ?: "drawable:img_sample_cement_stack"
            val result = repository.submitAudit(
                businessId = bizId,
                branchId = brId,
                templateId = _selectedTemplate.value.id,
                skuId = skuId,
                aiDetectedCount = aiDetectedCount,
                confirmedPhysicalCount = confirmedPhysicalCount,
                aiExplanation = aiExplanation,
                confidenceScore = confidenceScore,
                lightingFlag = lightingFlag,
                imageUriOrDrawable = imageRef,
                varianceReason = varianceReason,
                voiceNoteOrEvidence = voiceNoteOrEvidence,
                role = _userRole.value,
                staffDisplayName = effectiveStaffName,
                gpsCoordinates = _gpsStamp.value.first,
                deviceId = deviceStampId,
                isOnline = syncStatus.value.effectiveOnline
            )
            result.onSuccess { audit ->
                if (voiceNoteOrEvidence.isNotBlank()) {
                    addOcrEvidenceEntry("VOICE_NOTE", "${audit.skuName}: $voiceNoteOrEvidence")
                }
                if (audit.synced) _lastSyncedAtMs.value = System.currentTimeMillis()
                val varText = when {
                    audit.varianceUnits == 0 -> "Exact match (${audit.auditChainStatus})"
                    audit.varianceUnits > 0 -> "+${audit.varianceUnits} surplus (${audit.auditChainStatus})"
                    else -> "${audit.varianceUnits} shortage (${audit.auditChainStatus})"
                }
                _snackbarMessage.value = "Audit saved: $varText"
                _auditAiState.value = AiOperationState.Idle
            }.onFailure { err ->
                _snackbarMessage.value = err.message ?: "Failed to save audit."
            }
        }
    }

    fun runWaybillOcr(bitmap: Bitmap) {
        if (!syncStatus.value.effectiveOnline) {
            _waybillAiState.value = AiOperationState.Error(
                "Offline mode active: enter supplier details manually below."
            )
            return
        }
        val scaled = BitmapHelper.scaleBitmap(bitmap, 1280)
        val pack = activeVerticalPack.value

        viewModelScope.launch {
            _waybillAiState.value = AiOperationState.Loading
            try {
                val (result, modelUsed) = aiService.analyzeWaybillOrLabel(
                    bitmap = scaled,
                    industryName = pack.displayName
                )
                addOcrEvidenceEntry(
                    kind = "WAYBILL_OCR",
                    summary = "${result.supplierName} • ${result.waybillNumber} (${result.quantity} ${result.unitType})"
                )
                _waybillAiState.value = AiOperationState.Success(result, modelUsed)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Waybill OCR timed out", e)
                _waybillAiState.value = AiOperationState.Error(
                    "Waybill scan timed out. Retry or enter fields manually."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Waybill OCR failed", e)
                _waybillAiState.value = AiOperationState.Error(
                    e.localizedMessage ?: "Waybill extraction failed."
                )
            }
        }
    }

    fun submitIntakeRecord(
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
        applyRecommendedSellPrice: Boolean
    ) {
        val role = _userRole.value
        val allowed = role == UserRole.OWNER ||
            role == UserRole.ATTENDANT ||
            (role == UserRole.MANAGER && managerPermissions.value.allowIntakeOcr)
        if (!allowed) {
            _snackbarMessage.value = "Waybill intake is restricted by the Store Owner."
            return
        }
        val (bizId, brId) = activeWorkspace.value
        viewModelScope.launch {
            val result = repository.submitIntake(
                businessId = bizId,
                branchId = brId,
                templateId = _selectedTemplate.value.id,
                supplierName = supplierName,
                waybillNumber = waybillNumber,
                matchedSkuId = matchedSkuId,
                itemDescription = itemDescription,
                quantityAdded = quantityAdded,
                orderedQuantity = orderedQuantity,
                deliveredOnTime = deliveredOnTime,
                deliveryHours = deliveryHours,
                invoiceMatched = invoiceMatched,
                unitCostNaira = if (role == UserRole.ATTENDANT) 0.0 else unitCostNaira,
                batchNumber = batchNumber,
                expiryDateIso = expiryDateIso,
                nafdacNumber = nafdacNumber,
                sonStandard = sonStandard,
                complianceStatus = complianceStatus,
                complianceNotes = complianceNotes,
                nearExpiryFlag = nearExpiryFlag,
                applyRecommendedSellPrice = if (role == UserRole.ATTENDANT) false else applyRecommendedSellPrice,
                role = role,
                staffDisplayName = effectiveStaffName,
                isOnline = syncStatus.value.effectiveOnline
            )
            result.onSuccess { rec ->
                if (rec.synced) _lastSyncedAtMs.value = System.currentTimeMillis()
                _snackbarMessage.value = if (complianceStatus == ComplianceStatus.CLEARED) {
                    "Intake logged: +${rec.quantityAdded} units added."
                } else {
                    "Batch quarantined for Owner review."
                }
                _waybillAiState.value = AiOperationState.Idle
            }.onFailure { err ->
                _snackbarMessage.value = err.message ?: "Intake save failed."
            }
        }
    }

    fun evaluateSupplierWithAi(summary: SupplierReliabilitySummary) {
        if (!syncStatus.value.effectiveOnline) {
            _supplierAiEvalState.value = AiOperationState.Error(
                "Offline mode active: reconnect to run an AI supplier review."
            )
            return
        }
        val supplierIntakes = intakeRecords.value.filter {
            it.supplierName.trim().equals(summary.supplierName.trim(), ignoreCase = true)
        }
        viewModelScope.launch {
            _supplierAiEvalState.value = AiOperationState.Loading
            try {
                val (evaluation, modelUsed) = aiService.evaluateSupplierReliability(summary, supplierIntakes)
                _supplierAiEvalState.value = AiOperationState.Success(evaluation, modelUsed)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Supplier AI review timed out", e)
                _supplierAiEvalState.value = AiOperationState.Error("Supplier review timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Supplier AI review failed", e)
                _supplierAiEvalState.value = AiOperationState.Error(
                    e.localizedMessage ?: "Supplier review failed."
                )
            }
        }
    }

    fun clearSupplierAiEval() {
        _supplierAiEvalState.value = AiOperationState.Idle
    }

    private fun computeSupplierReliabilities(records: List<IntakeRecordEntity>): List<SupplierReliabilitySummary> {
        if (records.isEmpty()) return emptyList()
        return records
            .groupBy { it.supplierName.trim().ifBlank { "Walk-in Supplier" } }
            .map { (name, list) ->
                val total = list.size.coerceAtLeast(1)
                val onTimeCount = list.count { it.deliveredOnTime }
                val onTimePct = ((onTimeCount * 100.0) / total).roundToInt().coerceIn(0, 100)
                val avgHours = list.map { it.deliveryHours.coerceAtLeast(1) }.average().roundToInt()
                val speedScore = (
                    (onTimeCount.toDouble() / total) * 75.0 +
                        (25.0 - avgHours * 0.6).coerceIn(0.0, 25.0)
                    ).roundToInt().coerceIn(0, 100)

                val invoiceScore = list.map { rec ->
                    val ordered = rec.orderedQuantity.coerceAtLeast(1)
                    val qtyAccuracy = (1.0 - abs(rec.quantityAdded - ordered).toDouble() / ordered).coerceIn(0.0, 1.0)
                    val cleared = rec.complianceStatus == ComplianceStatus.CLEARED.name
                    val paperworkAccuracy = when {
                        rec.invoiceMatched && cleared -> 1.0
                        rec.invoiceMatched || cleared -> 0.5
                        else -> 0.0
                    }
                    (qtyAccuracy * 0.5 + paperworkAccuracy * 0.5) * 100.0
                }.average().roundToInt().coerceIn(0, 100)

                val overall = ((speedScore * 0.5) + (invoiceScore * 0.5)).roundToInt().coerceIn(0, 100)
                val tier = when {
                    overall >= 90 -> SupplierTier.PREFERRED
                    overall >= 70 -> SupplierTier.RELIABLE
                    else -> SupplierTier.AT_RISK
                }
                SupplierReliabilitySummary(
                    supplierName = name,
                    overallScore = overall,
                    deliverySpeedScore = speedScore,
                    invoiceAccuracyScore = invoiceScore,
                    onTimePercent = onTimePct,
                    avgDeliveryHours = avgHours,
                    invoiceAccuracyPercent = invoiceScore,
                    totalDeliveries = total,
                    clearedDeliveries = list.count { it.complianceStatus == ComplianceStatus.CLEARED.name },
                    tier = tier,
                    lastDeliveryTimestampMs = list.maxOfOrNull { it.timestampMs } ?: 0L
                )
            }
            .sortedWith(
                compareByDescending<SupplierReliabilitySummary> { it.overallScore }
                    .thenByDescending { it.totalDeliveries }
            )
    }

    fun releaseQuarantinedIntake(intake: IntakeRecordEntity) {
        val allowed = _userRole.value == UserRole.OWNER ||
            (_userRole.value == UserRole.MANAGER && managerPermissions.value.allowQuarantineOverride)
        if (!allowed) {
            _snackbarMessage.value = "Owner permission required to release quarantined stock."
            return
        }
        viewModelScope.launch {
            repository.clearQuarantinedIntake(
                intake = intake,
                role = _userRole.value,
                staffDisplayName = effectiveStaffName,
                isOnline = syncStatus.value.effectiveOnline
            )
            _snackbarMessage.value = "Released ${intake.itemDescription} (+${intake.quantityAdded}) into stock."
        }
    }

    fun updateCounterPrice(skuId: String, newSellPrice: Double) {
        val allowed = _userRole.value == UserRole.OWNER ||
            (_userRole.value == UserRole.MANAGER && managerPermissions.value.allowPriceUpdates)
        if (!allowed) {
            _snackbarMessage.value = "Owner permission required to adjust counter prices."
            return
        }
        val (bizId, brId) = activeWorkspace.value
        viewModelScope.launch {
            repository.updateSkuSellingPrice(bizId, brId, skuId, newSellPrice, syncStatus.value.effectiveOnline)
            _snackbarMessage.value = "Selling price updated to ${NairaFormatter.format(newSellPrice)}."
        }
    }

    fun submitCounterSale(
        skuId: String,
        inputQuantity: Int,
        useBulkUnit: Boolean,
        paymentMethod: PaymentMethod,
        creditCustomerId: String?
    ) {
        val role = _userRole.value
        val perms = managerPermissions.value
        val canSell = role == UserRole.OWNER || role == UserRole.ATTENDANT ||
            (role == UserRole.MANAGER && perms.allowCounterSales)
        if (!canSell) {
            _snackbarMessage.value = "Counter sales recording is restricted by the Store Owner."
            return
        }
        if (paymentMethod == PaymentMethod.ON_CREDIT) {
            val canCredit = role == UserRole.OWNER || role == UserRole.ATTENDANT ||
                (role == UserRole.MANAGER && perms.viewCreditLedger)
            if (!canCredit) {
                _snackbarMessage.value = "Credit sales require Owner or Credit Ledger permission."
                return
            }
        }
        val (bizId, brId) = activeWorkspace.value
        viewModelScope.launch {
            val skuSnapshot = skus.value.firstOrNull { it.id == skuId }
            val result = repository.submitSale(
                businessId = bizId,
                branchId = brId,
                templateId = _selectedTemplate.value.id,
                skuId = skuId,
                inputQuantity = inputQuantity,
                useBulkUnit = useBulkUnit,
                paymentMethod = paymentMethod,
                creditCustomerId = creditCustomerId,
                role = role,
                staffDisplayName = effectiveStaffName,
                isOnline = syncStatus.value.effectiveOnline
            )
            result.onSuccess { ledger ->
                if (ledger.synced) _lastSyncedAtMs.value = System.currentTimeMillis()
                if (skuSnapshot != null && paymentMethod != PaymentMethod.DAMAGE_WRITEOFF) {
                    val retailUnits = abs(ledger.deltaUnits)
                    val unitLabel = if (useBulkUnit) skuSnapshot.bulkUnitName else skuSnapshot.retailUnitName
                    val total = retailUnits * skuSnapshot.sellingPriceNaira
                    _lastSaleReceipt.value = buildWhatsAppSaleReceipt(
                        skuName = skuSnapshot.name,
                        qtyLabel = "$inputQuantity $unitLabel ($retailUnits ${skuSnapshot.retailUnitName}s)",
                        totalAmount = total,
                        paymentMethod = paymentMethod
                    )
                }
                _snackbarMessage.value = "${paymentMethod.label} recorded • Remaining: ${ledger.balanceAfter}"
            }.onFailure { err ->
                _snackbarMessage.value = err.message ?: "Could not record entry."
            }
        }
    }

    fun dismissLastSaleReceipt() {
        _lastSaleReceipt.value = null
    }

    fun recordCreditRepayment(customerId: String, amountNaira: Double) {
        val role = _userRole.value
        val allowed = role == UserRole.OWNER ||
            (role == UserRole.MANAGER && managerPermissions.value.viewCreditLedger)
        if (!allowed) {
            _snackbarMessage.value = "Credit ledger permissions required to record repayments."
            return
        }
        val (bizId, brId) = activeWorkspace.value
        viewModelScope.launch {
            val result = repository.recordCreditRepayment(
                businessId = bizId,
                branchId = brId,
                templateId = _selectedTemplate.value.id,
                customerId = customerId,
                amountNaira = amountNaira,
                role = role,
                staffDisplayName = effectiveStaffName,
                isOnline = syncStatus.value.effectiveOnline
            )
            result.onSuccess {
                _snackbarMessage.value = "Recorded repayment of ${NairaFormatter.format(amountNaira)}."
            }.onFailure { err ->
                _snackbarMessage.value = err.message ?: "Repayment failed."
            }
        }
    }

    // Live Voice Conversation Control
    fun startVoiceConversation() {
        val role = _userRole.value
        val perms = managerPermissions.value
        if (role == UserRole.MANAGER && !perms.allowVoiceAssistant) {
            _snackbarMessage.value = "Voice Assistant is restricted by the Store Owner."
            return
        }
        if (!syncStatus.value.effectiveOnline) {
            _snackbarMessage.value = "Voice conversation requires an active internet connection."
            return
        }
        viewModelScope.launch {
            voiceService.startSession(
                role = role,
                permissions = perms,
                template = _selectedTemplate.value,
                bridge = createVoiceBridge()
            )
        }
    }

    fun stopVoiceConversation() {
        viewModelScope.launch {
            voiceService.stopSession()
        }
    }

    fun sendVoiceQuickPrompt(prompt: String) {
        viewModelScope.launch {
            voiceService.sendQuickTextPrompt(prompt)
        }
    }

    private fun workspaceDisplayLabel(): String {
        val bizName = activeBusiness.value?.name ?: _selectedTemplate.value.depotName
        val brName = activeBranch.value?.name
        return if (!brName.isNullOrBlank()) "$bizName — $brName" else bizName
    }

    private fun createVoiceBridge(): VoiceSystemBridge = object : VoiceSystemBridge {
        private val isOwnerOrFinancials: Boolean
            get() = _userRole.value == UserRole.OWNER ||
                (_userRole.value == UserRole.MANAGER && managerPermissions.value.viewFinancialValues)

        override fun getStoreSummary(): String {
            val metrics = dashboardMetrics.value
            val skuList = skus.value
            val totalUnits = skuList.sumOf { it.currentBookStock }
            return buildString {
                append("Workspace: ${workspaceDisplayLabel()} (${activeVerticalPack.value.displayName}). ")
                append("Active SKUs: ${skuList.size}, Total units: $totalUnits. ")
                if (isOwnerOrFinancials) {
                    append("Total physical stock value: ${NairaFormatter.format(metrics.totalStockValueNaira)}. ")
                    append("Today sales and collections: ${NairaFormatter.format(metrics.todaySalesAndCollectionsNaira)}. ")
                } else {
                    append("Financial valuation is hidden for your role. ")
                }
                append("Variances flagged: ${metrics.activeVarianceCount}. ")
                append("Low stock items: ${metrics.lowStockSkus.size}. ")
                append("Quarantined batches: ${metrics.quarantinedCount}.")
            }
        }

        override fun getAlertsAndVariances(): String {
            val metrics = dashboardMetrics.value
            val parts = mutableListOf<String>()
            if (metrics.lowStockSkus.isNotEmpty()) {
                parts += "Low stock: " + metrics.lowStockSkus.joinToString("; ") {
                    "${it.name} has ${it.currentBookStock} ${it.retailUnitName}s (reorder point ${it.reorderPoint})"
                }
            }
            if (metrics.varianceSkus.isNotEmpty()) {
                parts += "Variances: " + metrics.varianceSkus.joinToString("; ") {
                    val diff = it.lastVerifiedCount - it.currentBookStock
                    "${it.name}: verified ${it.lastVerifiedCount} vs book ${it.currentBookStock} ($diff)"
                }
            }
            if (isOwnerOrFinancials && metrics.costJumpSkus.isNotEmpty()) {
                parts += "Supplier cost jumps: " + metrics.costJumpSkus.joinToString("; ") {
                    "${it.name} now costs ${NairaFormatter.format(it.costPriceNaira)}"
                }
            }
            if (metrics.quarantinedCount > 0) {
                parts += "${metrics.quarantinedCount} intake batch(es) currently quarantined."
            }
            return if (parts.isEmpty()) "All SKUs are healthy with zero variances or low-stock alerts." else parts.joinToString(" | ")
        }

        override fun lookupSku(query: String): String {
            val q = query.trim().lowercase()
            if (q.isBlank()) return "Please specify a product name or SKU code to look up."
            val match = skus.value.firstOrNull {
                it.name.lowercase().contains(q) || it.skuCode.lowercase().contains(q)
            } ?: return "No product found matching '$query' in ${workspaceDisplayLabel()}."

            return buildString {
                append("${match.name}: ${match.currentBookStock} ${match.retailUnitName}s on book, ")
                append("last verified count ${match.lastVerifiedCount}. ")
                append("1 ${match.bulkUnitName} = ${match.unitsPerBulk} ${match.retailUnitName}s. ")
                append("Selling price: ${NairaFormatter.format(match.sellingPriceNaira)} per ${match.retailUnitName}. ")
                if (isOwnerOrFinancials) {
                    append("Cost price: ${NairaFormatter.format(match.costPriceNaira)}. ")
                }
            }
        }

        override fun listCreditDebtors(): String {
            val allowed = _userRole.value == UserRole.OWNER ||
                (_userRole.value == UserRole.MANAGER && managerPermissions.value.viewCreditLedger)
            if (!allowed) return "Credit ledger viewing is restricted for your role."
            val list = creditCustomers.value.filter { it.outstandingBalanceNaira > 0 }
            if (list.isEmpty()) return "No outstanding customer credit balances."
            val total = list.sumOf { it.outstandingBalanceNaira }
            return "Total owed: ${NairaFormatter.format(total)}. " +
                list.joinToString("; ") {
                    val days = NairaFormatter.daysBetween(it.oldestInvoiceTimestampMs)
                    "${it.customerName} (${it.businessOrSiteName}) owes ${NairaFormatter.format(it.outstandingBalanceNaira)}, $days days aging"
                }
        }

        override fun recordSale(skuName: String, quantity: Int, paymentMethod: String): String {
            val allowed = _userRole.value == UserRole.OWNER ||
                _userRole.value == UserRole.ATTENDANT ||
                (_userRole.value == UserRole.MANAGER && managerPermissions.value.allowCounterSales)
            if (!allowed) return "Counter sales recording is restricted by the Store Owner."
            val q = skuName.trim().lowercase()
            if (q.isBlank()) return "Please specify which product to record."
            if (quantity !in 1..100_000) return "Specify a valid quantity between 1 and 100,000."
            val sku = skus.value.firstOrNull { it.name.lowercase().contains(q) }
                ?: return "Could not find product '$skuName' to record sale."
            if (quantity > sku.currentBookStock) {
                return "Insufficient stock: only ${sku.currentBookStock} ${sku.retailUnitName}(s) of ${sku.name} available."
            }
            val method = when (paymentMethod.uppercase()) {
                "TRANSFER_POS", "POS", "TRANSFER" -> PaymentMethod.TRANSFER_POS
                "DAMAGE_WRITEOFF", "DAMAGE", "BROKEN" -> PaymentMethod.DAMAGE_WRITEOFF
                else -> PaymentMethod.CASH
            }
            submitCounterSale(
                skuId = sku.id,
                inputQuantity = quantity,
                useBulkUnit = false,
                paymentMethod = method,
                creditCustomerId = null
            )
            val total = quantity * sku.sellingPriceNaira
            return "Recorded $quantity ${sku.retailUnitName}(s) of ${sku.name} via ${method.label} (${NairaFormatter.format(total)})."
        }

        override fun updateSkuPrice(skuName: String, newPriceNaira: Double): String {
            val allowed = _userRole.value == UserRole.OWNER ||
                (_userRole.value == UserRole.MANAGER && managerPermissions.value.allowPriceUpdates)
            if (!allowed) return "Price updates are restricted to the Store Owner."
            if (!newPriceNaira.isFinite() || newPriceNaira <= 0.0) return "Provide a positive Naira price."
            val q = skuName.trim().lowercase()
            if (q.isBlank()) return "Please specify which product price to update."
            val sku = skus.value.firstOrNull { it.name.lowercase().contains(q) }
                ?: return "Could not find product '$skuName'."
            updateCounterPrice(sku.id, newPriceNaira)
            return "Updated ${sku.name} selling price to ${NairaFormatter.format(newPriceNaira)}."
        }

        override fun switchTemplate(templateId: String): String {
            if (_userRole.value == UserRole.ATTENDANT) {
                return "Switching store depots requires Owner or Manager mode."
            }
            val target = IndustryTemplate.fromId(templateId)
            selectTemplate(target)
            return "Switched active workspace to ${workspaceDisplayLabel()}."
        }

        override fun getSupplierReliability(): String {
            val list = supplierReliabilities.value
            if (list.isEmpty()) {
                return "No supplier deliveries logged yet for ${workspaceDisplayLabel()}."
            }
            return list.joinToString("; ") { s ->
                "${s.supplierName}: overall score ${s.overallScore}/100 (${s.tier.label}), " +
                    "delivery speed ${s.onTimePercent}% on-time (${s.avgDeliveryHours}h avg), " +
                    "invoice accuracy ${s.invoiceAccuracyPercent}% across ${s.totalDeliveries} delivery(ies)"
            }
        }
    }

    fun buildWhatsAppExecutiveSummary(): String {
        val label = workspaceDisplayLabel()
        val metrics = dashboardMetrics.value
        val skuList = skus.value
        return buildString {
            appendLine("*STOCKLENS DAILY BRIEF*")
            appendLine("Workspace: $label")
            appendLine("Stock Value: ${NairaFormatter.format(metrics.totalStockValueNaira)}")
            appendLine("Today Sales + Credit In: ${NairaFormatter.format(metrics.todaySalesAndCollectionsNaira)}")
            appendLine("Variance Rate: ${"%.1f".format(metrics.varianceRatePercent)}%")
            appendLine()
            if (metrics.varianceSkus.isNotEmpty()) {
                appendLine("*STOCK VARIANCES (${metrics.activeVarianceCount}):*")
                metrics.varianceSkus.forEach { sku ->
                    val diff = sku.lastVerifiedCount - sku.currentBookStock
                    val valDiff = diff * sku.costPriceNaira
                    appendLine("• ${sku.name}: Book ${sku.currentBookStock} vs Verified ${sku.lastVerifiedCount} ($diff ${sku.retailUnitName}s | ${NairaFormatter.format(valDiff)})")
                }
                appendLine()
            }
            if (metrics.lowStockSkus.isNotEmpty()) {
                appendLine("*SUPPLIER REORDER LIST:*")
                metrics.lowStockSkus.forEach { sku ->
                    val suggestQty = (sku.reorderPoint * 2) - sku.currentBookStock
                    appendLine("• ${sku.name}: ${sku.currentBookStock} left -> Reorder $suggestQty ${sku.retailUnitName}s")
                }
                appendLine()
            }
            val totalReceivables = creditCustomers.value.sumOf { it.outstandingBalanceNaira }
            if (totalReceivables > 0) {
                appendLine("*TRADE CREDIT OUTSTANDING:* ${NairaFormatter.format(totalReceivables)} (${metrics.overdueCreditCount} overdue)")
            }
            if (metrics.lowStockSkus.isEmpty() && metrics.varianceSkus.isEmpty()) {
                appendLine("All ${skuList.size} tracked SKUs reconciled with zero variances.")
            }
            appendLine("Verified via StockLens")
        }
    }

    fun buildWhatsAppCreditReminder(customer: CreditCustomerEntity): String {
        val aging = NairaFormatter.daysBetween(customer.oldestInvoiceTimestampMs)
        return buildString {
            appendLine("Good day ${customer.customerName},")
            appendLine()
            appendLine("Friendly reminder from *${workspaceDisplayLabel()}* regarding your trade account (${customer.businessOrSiteName}):")
            appendLine("• Last supply: ${customer.lastPurchaseSummary}")
            appendLine("• Outstanding Balance: *${NairaFormatter.format(customer.outstandingBalanceNaira)}*")
            appendLine("• Invoice Aging: $aging days")
            appendLine()
            appendLine("Kindly share transfer receipt once remitted so we can update your ledger. Thank you for your continued business!")
        }
    }

    fun buildShiftHandoverSummary(
        cashSalesNaira: Double,
        transferSalesNaira: Double,
        creditSalesNaira: Double,
        endOfDayPhotoVerified: Boolean
    ): String {
        val metrics = dashboardMetrics.value
        return buildString {
            appendLine("*STOCKLENS SHIFT HANDOVER*")
            appendLine("Workspace: ${workspaceDisplayLabel()}")
            appendLine("Closed by: $effectiveStaffName (${_userRole.value.label})")
            appendLine()
            appendLine("• Cash Sales: ${NairaFormatter.format(cashSalesNaira)}")
            appendLine("• Transfer / POS: ${NairaFormatter.format(transferSalesNaira)}")
            appendLine("• Credit Issued: ${NairaFormatter.format(creditSalesNaira)}")
            appendLine("• End-of-Day Stack Photo: ${if (endOfDayPhotoVerified) "Verified" else "Pending"}")
            appendLine("• Active Variances: ${metrics.activeVarianceCount}")
            appendLine("• Items Low on Stock: ${metrics.lowStockSkus.size}")
        }
    }

    fun buildWhatsAppRestockOrder(itemsToOrder: List<SkuEntity>): String {
        val label = workspaceDisplayLabel()
        return buildString {
            appendLine("*RESTOCK PURCHASE ORDER — $label*")
            appendLine("Category: ${activeVerticalPack.value.displayName}")
            appendLine()
            itemsToOrder.forEach { sku ->
                val qty = ((sku.reorderPoint * 2) - sku.currentBookStock).coerceAtLeast(sku.unitsPerBulk)
                appendLine("• ${sku.name} (${sku.skuCode}): Order $qty ${sku.retailUnitName}s (Current: ${sku.currentBookStock})")
            }
            appendLine()
            appendLine("Please confirm availability and current wholesale price. Thank you.")
        }
    }

    fun buildWhatsAppSaleReceipt(
        skuName: String,
        qtyLabel: String,
        totalAmount: Double,
        paymentMethod: PaymentMethod
    ): String {
        val label = workspaceDisplayLabel()
        return buildString {
            appendLine("*RECEIPT — $label*")
            appendLine("Item: $skuName")
            appendLine("Qty: $qtyLabel")
            appendLine("Payment: ${paymentMethod.label}")
            appendLine("Total: *${NairaFormatter.format(totalAmount)}*")
            appendLine("Served by: $effectiveStaffName")
            appendLine("Thank you for buying from $label!")
        }
    }

    fun buildSocialCaption(
        sku: SkuEntity?,
        language: CaptionLanguage,
        staffRole: UserRole
    ): String {
        val label = workspaceDisplayLabel()
        val link = buildStorefrontLink(sku?.id, staffRole)
        val buffer = _buyerShopConfig.value.safetyStockBuffer
        return if (sku != null) {
            val available = (sku.currentBookStock - buffer).coerceAtLeast(0)
            val priceText = NairaFormatter.format(sku.sellingPriceNaira)
            if (language == CaptionLanguage.ENGLISH) {
                buildString {
                    appendLine("Verified In-Stock Today at $label")
                    appendLine()
                    appendLine(sku.name)
                    appendLine("Price: $priceText per ${sku.retailUnitName} (1 ${sku.bulkUnitName} = ${sku.unitsPerBulk} ${sku.retailUnitName}s)")
                    appendLine("Ready for dispatch: $available ${sku.retailUnitName}s physically verified on floor.")
                    appendLine()
                    appendLine("Order or check live price: $link")
                }
            } else {
                buildString {
                    appendLine("Original stock don land! Verified today for $label")
                    appendLine()
                    appendLine("${sku.name} — $priceText per ${sku.retailUnitName}.")
                    appendLine("$available ${sku.retailUnitName}s dey ground sharp-sharp for pickup or waybill.")
                    appendLine("No story, direct depot price!")
                    appendLine()
                    appendLine("Tap link make you order or chat us: $link")
                }
            }
        } else {
            val inStockCount = skus.value.count { (it.currentBookStock - buffer) > 0 }
            if (language == CaptionLanguage.ENGLISH) {
                "Shop verified physical stock at $label ($inStockCount items ready today). Check live Naira prices & reserve directly: $link"
            } else {
                "Come buy verified market for $label! $inStockCount items dey ground today with correct Naira price. Check live stock here: $link"
            }
        }
    }

    fun buildStorefrontLink(skuId: String?, staffRole: UserRole): String {
        val bizSlug = _activeBusinessId.value
        val brSlug = _activeBranchId.value
        val base = "https://stocklens.shop/$bizSlug/$brSlug"
        return if (skuId != null) {
            "$base/$skuId?ref=${staffRole.refSlug}"
        } else {
            "$base?ref=${staffRole.refSlug}"
        }
    }

    // Store Configurator & AI Shopping Agent Controls (Owner Only for changes, scoped by workspace)
    private fun updateBuyerShopConfig(transform: (BuyerShopConfig) -> BuyerShopConfig) {
        val next = transform(_buyerShopConfig.value)
        _buyerShopConfig.value = next
        buyerConfigByWorkspace[workspaceKey()] = next
    }

    fun toggleAiShopAgent(enabled: Boolean) {
        if (_userRole.value != UserRole.OWNER) {
            _snackbarMessage.value = "Only Store Owner can enable or pause the AI Shopping Agent."
            return
        }
        updateBuyerShopConfig { it.copy(aiAgentEnabled = enabled) }
        _snackbarMessage.value = if (enabled) "AI Shopping Agent activated for this branch." else "AI Shopping Agent paused."
    }

    fun adjustSafetyStockBuffer(delta: Int) {
        if (_userRole.value != UserRole.OWNER) {
            _snackbarMessage.value = "Only Store Owner can change safety stock buffers."
            return
        }
        updateBuyerShopConfig { it.copy(safetyStockBuffer = (it.safetyStockBuffer + delta).coerceIn(0, 50)) }
    }

    fun togglePriceFloorLock(locked: Boolean) {
        if (_userRole.value != UserRole.OWNER) return
        updateBuyerShopConfig { it.copy(priceFloorLocked = locked) }
    }

    fun toggleCreditEscalation(escalate: Boolean) {
        if (_userRole.value != UserRole.OWNER) return
        updateBuyerShopConfig { it.copy(escalateCreditAndDiscount = escalate) }
    }

    fun toggleDepartment(dept: StoreDepartment) {
        if (_userRole.value != UserRole.OWNER) {
            _snackbarMessage.value = "Only Store Owner can customize store departments."
            return
        }
        val current = _buyerShopConfig.value.enabledDepartments.toMutableSet()
        if (dept in current && current.size > 1) {
            current.remove(dept)
        } else {
            current.add(dept)
        }
        updateBuyerShopConfig { it.copy(enabledDepartments = current) }
    }

    fun saveCustomSku(
        existingSku: SkuEntity?,
        name: String,
        department: StoreDepartment,
        bulkUnitName: String,
        retailUnitName: String,
        unitsPerBulk: Int,
        costPriceNaira: Double,
        sellingPriceNaira: Double,
        marginPercentFloor: Double,
        reorderPoint: Int,
        initialStock: Int,
        countingMode: CountingMode
    ) {
        if (_userRole.value != UserRole.OWNER) {
            _snackbarMessage.value = "Only Store Owner can add or edit store items."
            return
        }
        val cleanName = name.trim()
        if (cleanName.isBlank()) {
            _snackbarMessage.value = "Enter a product name."
            return
        }
        val safeBulkUnits = unitsPerBulk.coerceAtLeast(1)
        val tpl = _selectedTemplate.value
        val (bizId, brId) = activeWorkspace.value
        val isNew = existingSku == null
        val target = existingSku?.copy(
            name = cleanName,
            category = department.label,
            bulkUnitName = bulkUnitName.ifBlank { "Carton" },
            retailUnitName = retailUnitName.ifBlank { "Piece" },
            unitsPerBulk = safeBulkUnits,
            costPriceNaira = costPriceNaira.coerceAtLeast(1.0),
            sellingPriceNaira = sellingPriceNaira.coerceAtLeast(1.0),
            marginPercentFloor = marginPercentFloor.coerceIn(1.0, 80.0),
            reorderPoint = reorderPoint.coerceAtLeast(1),
            countingMode = countingMode.label
        ) ?: SkuEntity(
            id = "sku_${UUID.randomUUID().toString().take(8)}",
            templateId = tpl.id,
            name = cleanName,
            skuCode = "SL-${cleanName.take(3).uppercase()}-${(100..999).random()}",
            category = department.label,
            bulkUnitName = bulkUnitName.ifBlank { "Carton" },
            retailUnitName = retailUnitName.ifBlank { "Piece" },
            unitsPerBulk = safeBulkUnits,
            openingStock = initialStock.coerceAtLeast(0),
            currentBookStock = initialStock.coerceAtLeast(0),
            lastVerifiedCount = initialStock.coerceAtLeast(0),
            reorderPoint = reorderPoint.coerceAtLeast(1),
            costPriceNaira = costPriceNaira.coerceAtLeast(1.0),
            previousCostPriceNaira = costPriceNaira.coerceAtLeast(1.0),
            sellingPriceNaira = sellingPriceNaira.coerceAtLeast(1.0),
            marginPercentFloor = marginPercentFloor.coerceIn(1.0, 80.0),
            regulatoryCode = "CUSTOM-SKU",
            expiryDateIso = null,
            sampleDrawableKey = activeVerticalPack.value.sampleLabels.firstOrNull()?.second
                ?: "drawable:img_sample_cement_stack",
            countingMode = countingMode.label,
            businessId = bizId,
            branchId = brId
        )

        viewModelScope.launch {
            repository.upsertCustomSku(target, isNew, syncStatus.value.effectiveOnline)
            _snackbarMessage.value = if (isNew) {
                "Added $cleanName (${department.label}) to ${activeBranch.value?.name ?: "branch"}."
            } else {
                "Updated $cleanName settings."
            }
        }
    }

    fun initBuyerShopPreview(initialSkuId: String?) {
        val label = workspaceDisplayLabel()
        val focusSku = initialSkuId?.let { id -> skus.value.firstOrNull { it.id == id } }
        val welcomeText = if (focusSku != null) {
            val sellable = (focusSku.currentBookStock - _buyerShopConfig.value.safetyStockBuffer).coerceAtLeast(0)
            "Welcome to $label. ${focusSku.name} is verified in stock at ${NairaFormatter.format(focusSku.sellingPriceNaira)} per ${focusSku.retailUnitName} ($sellable ready for dispatch). How many would you like?"
        } else {
            "Welcome to $label. Ask me for live Naira prices, availability, or reserve items for pickup or delivery."
        }
        val initial = listOf(
            BuyerChatMessage(
                id = System.currentTimeMillis(),
                isBuyer = false,
                text = welcomeText,
                matchedSkuId = focusSku?.id,
                suggestedQty = if (focusSku != null) 2 else 0
            )
        )
        _buyerChatMessages.value = initial
        buyerChatByWorkspace[workspaceKey()] = initial
    }

    fun sendBuyerChatMessage(text: String) {
        val clean = text.trim()
        if (clean.isBlank()) return
        val cfg = _buyerShopConfig.value
        val key = workspaceKey()
        val userMsg = BuyerChatMessage(id = System.currentTimeMillis(), isBuyer = true, text = clean)
        val afterUser = _buyerChatMessages.value + userMsg
        _buyerChatMessages.value = afterUser
        buyerChatByWorkspace[key] = afterUser

        if (!cfg.aiAgentEnabled) {
            val reply = _buyerChatMessages.value + BuyerChatMessage(
                id = System.currentTimeMillis() + 1,
                isBuyer = false,
                text = "AI Shopping Agent is currently paused by the Store Owner. Please call the depot counter or tap Reserve on any listed item."
            )
            _buyerChatMessages.value = reply
            buyerChatByWorkspace[key] = reply
            return
        }

        if (!syncStatus.value.effectiveOnline) {
            val reply = _buyerChatMessages.value + BuyerChatMessage(
                id = System.currentTimeMillis() + 1,
                isBuyer = false,
                text = "You appear offline right now. Check the live catalog cards above or reconnect for instant AI chat."
            )
            _buyerChatMessages.value = reply
            buyerChatByWorkspace[key] = reply
            return
        }

        val storeNameSnapshot = workspaceDisplayLabel()
        viewModelScope.launch {
            _buyerChatLoading.value = true
            try {
                val (reply, _) = aiService.chatWithBuyerAgent(
                    buyerMessage = clean,
                    storeName = storeNameSnapshot,
                    catalogSkus = skus.value,
                    safetyBuffer = cfg.safetyStockBuffer,
                    priceFloorLocked = cfg.priceFloorLocked,
                    escalateCreditAndDiscount = cfg.escalateCreditAndDiscount,
                    chatHistory = _buyerChatMessages.value
                )
                val agentMsg = BuyerChatMessage(
                    id = System.currentTimeMillis() + 2,
                    isBuyer = false,
                    text = if (reply.escalateToOwner && reply.escalationReason.isNotBlank()) {
                        "${reply.replyText}\n\n[Escalated to Owner: ${reply.escalationReason}]"
                    } else {
                        reply.replyText
                    },
                    matchedSkuId = reply.matchedSkuId,
                    suggestedQty = reply.suggestedOrderQty,
                    escalated = reply.escalateToOwner
                )
                if (workspaceKey() == key) {
                    val updated = _buyerChatMessages.value + agentMsg
                    _buyerChatMessages.value = updated
                    buyerChatByWorkspace[key] = updated
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Buyer AI agent error: ${e.message}", e)
                if (workspaceKey() == key) {
                    val errList = _buyerChatMessages.value + BuyerChatMessage(
                        id = System.currentTimeMillis() + 3,
                        isBuyer = false,
                        text = "Unable to reach AI Shop Assistant right now (${e.localizedMessage ?: "network error"}). You can still reserve any in-stock item directly."
                    )
                    _buyerChatMessages.value = errList
                    buyerChatByWorkspace[key] = errList
                }
            } finally {
                _buyerChatLoading.value = false
            }
        }
    }

    fun reserveFromBuyerShop(
        sku: SkuEntity,
        quantity: Int,
        buyerName: String,
        staffRef: String
    ) {
        val sellable = (sku.currentBookStock - _buyerShopConfig.value.safetyStockBuffer).coerceAtLeast(0)
        if (quantity <= 0 || quantity > sellable) {
            _snackbarMessage.value = "Only $sellable ${sku.retailUnitName}s available after safety stock buffer."
            return
        }
        val (bizId, brId) = activeWorkspace.value
        val key = workspaceKey(bizId, brId)
        viewModelScope.launch {
            val res = repository.submitBuyerReservation(
                businessId = bizId,
                branchId = brId,
                templateId = _selectedTemplate.value.id,
                skuId = sku.id,
                quantity = quantity,
                buyerName = buyerName,
                staffRef = staffRef,
                isOnline = syncStatus.value.effectiveOnline
            )
            res.onSuccess {
                val total = quantity * sku.sellingPriceNaira
                if (workspaceKey() == key) {
                    val updated = _buyerChatMessages.value + BuyerChatMessage(
                        id = System.currentTimeMillis() + 4,
                        isBuyer = false,
                        text = "Order Reserved! $quantity ${sku.retailUnitName}(s) of ${sku.name} (${NairaFormatter.format(total)}) deducted from live stock & attributed to ref=$staffRef."
                    )
                    _buyerChatMessages.value = updated
                    buyerChatByWorkspace[key] = updated
                }
                _snackbarMessage.value = "Buyer order reserved (${NairaFormatter.format(total)}) • Ref: $staffRef"
            }.onFailure { err ->
                _snackbarMessage.value = err.message ?: "Reservation failed."
            }
        }
    }
}
