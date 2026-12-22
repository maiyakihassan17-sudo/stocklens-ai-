package com.example.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.SkuEntity
import com.example.data.model.UserRole
import com.example.ui.components.AddBranchDialog
import com.example.ui.components.BusinessOnboardingSheet
import com.example.ui.components.BuyerShopPreviewSheet
import com.example.ui.components.CustomSkuDialog
import com.example.ui.components.ManagerPermissionsSheet
import com.example.ui.components.ShareAndSellSheet
import com.example.ui.components.StockLensTopChrome
import com.example.ui.components.VoiceAssistantSheet
import com.example.ui.components.WorkspaceSwitcherSheet
import com.example.ui.screens.CameraAuditScreen
import com.example.ui.screens.CounterSalesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.IntakeTriageScreen
import com.example.ui.screens.PlansScreen
import com.example.ui.screens.RestockScreen
import com.example.ui.screens.signOutCleanly
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.PureWhite
import com.example.ui.viewmodel.OwnerPinDialogMode
import com.example.ui.viewmodel.OwnerPinDialogState
import com.example.ui.viewmodel.StockLensViewModel
import kotlinx.coroutines.launch

const val ROUTE_COMMAND = "command"
const val ROUTE_SCAN_AUDIT = "scan_audit"
const val ROUTE_INTAKE = "intake"
const val ROUTE_COUNTER = "counter"
const val ROUTE_RESTOCK = "restock"
const val ROUTE_PLANS = "plans"

private data class NavDestinationItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TabDestinations = listOf(
    NavDestinationItem(
        route = ROUTE_COMMAND,
        label = "Overview",
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_command"
    ),
    NavDestinationItem(
        route = ROUTE_SCAN_AUDIT,
        label = "Scan",
        selectedIcon = Icons.Filled.CameraAlt,
        unselectedIcon = Icons.Outlined.CameraAlt,
        testTag = "nav_scan_audit"
    ),
    NavDestinationItem(
        route = ROUTE_COUNTER,
        label = "Ledger",
        selectedIcon = Icons.AutoMirrored.Filled.ReceiptLong,
        unselectedIcon = Icons.AutoMirrored.Outlined.ReceiptLong,
        testTag = "nav_counter"
    ),
    NavDestinationItem(
        route = ROUTE_PLANS,
        label = "Plans",
        selectedIcon = Icons.Filled.WorkspacePremium,
        unselectedIcon = Icons.Outlined.WorkspacePremium,
        testTag = "nav_plans"
    )
)

@Composable
fun StockLensApp(viewModel: StockLensViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val role by viewModel.userRole.collectAsStateWithLifecycle()
    val permissions by viewModel.managerPermissions.collectAsStateWithLifecycle()
    val selectedTemplate by viewModel.selectedTemplate.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val skus by viewModel.skus.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val ledgerEntries by viewModel.ledgerEntries.collectAsStateWithLifecycle()
    val intakeRecords by viewModel.intakeRecords.collectAsStateWithLifecycle()
    val creditCustomers by viewModel.creditCustomers.collectAsStateWithLifecycle()
    val auditAiState by viewModel.auditAiState.collectAsStateWithLifecycle()
    val waybillAiState by viewModel.waybillAiState.collectAsStateWithLifecycle()
    val supplierReliabilities by viewModel.supplierReliabilities.collectAsStateWithLifecycle()
    val supplierAiEvalState by viewModel.supplierAiEvalState.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val gpsStamp by viewModel.gpsStamp.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val buyerShopConfig by viewModel.buyerShopConfig.collectAsStateWithLifecycle()
    val buyerChatMessages by viewModel.buyerChatMessages.collectAsStateWithLifecycle()
    val buyerChatLoading by viewModel.buyerChatLoading.collectAsStateWithLifecycle()
    val lastSaleReceipt by viewModel.lastSaleReceipt.collectAsStateWithLifecycle()
    val subscriptionState by viewModel.subscriptionState.collectAsStateWithLifecycle()
    val comingSoonFeatures by viewModel.comingSoonFeatures.collectAsStateWithLifecycle()
    val hasOwnerPin by viewModel.hasOwnerPin.collectAsStateWithLifecycle()
    val ownerPinDialog by viewModel.ownerPinDialog.collectAsStateWithLifecycle()
    val businesses by viewModel.businesses.collectAsStateWithLifecycle()
    val allBranches by viewModel.allBranches.collectAsStateWithLifecycle()
    val activeBusinessId by viewModel.activeBusinessId.collectAsStateWithLifecycle()
    val activeBranchId by viewModel.activeBranchId.collectAsStateWithLifecycle()
    val activeBusiness by viewModel.activeBusiness.collectAsStateWithLifecycle()
    val activeBranch by viewModel.activeBranch.collectAsStateWithLifecycle()
    val activeVerticalPack by viewModel.activeVerticalPack.collectAsStateWithLifecycle()
    val planEntitlements by viewModel.planEntitlements.collectAsStateWithLifecycle()

    var showPermissionsSheet by remember { mutableStateOf(false) }
    var showVoiceSheet by remember { mutableStateOf(false) }
    var showShareSheet by remember { mutableStateOf(false) }
    var shareTargetSku by remember { mutableStateOf<SkuEntity?>(null) }
    var showBuyerShopPreview by remember { mutableStateOf(false) }
    var buyerPreviewInitialSkuId by remember { mutableStateOf<String?>(null) }
    var showCustomSkuDialog by remember { mutableStateOf(false) }
    var editingSku by remember { mutableStateOf<SkuEntity?>(null) }
    var ledgerQuickAction by remember { mutableStateOf<String?>(null) }
    var showWorkspaceSwitcher by remember { mutableStateOf(false) }
    var showBusinessOnboarding by remember { mutableStateOf(false) }
    var showAddBranchDialog by remember { mutableStateOf(false) }

    fun canAccess(route: String): Boolean = when (role) {
        UserRole.OWNER -> true
        UserRole.ATTENDANT -> route in setOf(ROUTE_COMMAND, ROUTE_SCAN_AUDIT, ROUTE_INTAKE, ROUTE_COUNTER, ROUTE_RESTOCK)
        UserRole.MANAGER -> when (route) {
            ROUTE_PLANS -> false
            ROUTE_COUNTER -> permissions.allowCounterSales || permissions.viewCreditLedger || permissions.viewAuditHistory
            else -> permissions.canAccessRoute(route)
        }
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    fun navigateTo(route: String) {
        if (route == ROUTE_PLANS && role != UserRole.OWNER) {
            viewModel.showMessage("Owner PIN required to access Plans & Billing.")
            viewModel.selectRole(UserRole.OWNER)
            return
        }
        if (!canAccess(route)) {
            viewModel.showMessage("Access to this section is restricted by the Store Owner.")
            return
        }
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    // Automatically redirect Manager or Attendant if current route becomes restricted
    LaunchedEffect(role, permissions, currentRoute) {
        if (currentRoute != null && !canAccess(currentRoute)) {
            val fallback = when (role) {
                UserRole.OWNER -> ROUTE_COMMAND
                UserRole.ATTENDANT -> ROUTE_COMMAND
                UserRole.MANAGER -> listOf(ROUTE_COMMAND, ROUTE_SCAN_AUDIT, ROUTE_COUNTER, ROUTE_RESTOCK)
                    .firstOrNull { canAccess(it) } ?: ROUTE_SCAN_AUDIT
            }
            if (currentRoute != fallback) {
                navigateTo(fallback)
            }
        }
    }

    if (showPermissionsSheet) {
        ManagerPermissionsSheet(
            role = role,
            ownerDisplayName = viewModel.ownerDisplayName.ifBlank { "Store Owner" },
            currentPermissions = permissions,
            onSavePermissions = viewModel::saveManagerPermissions,
            onSwitchToOwner = { viewModel.selectRole(UserRole.OWNER) },
            onDismiss = { showPermissionsSheet = false }
        )
    }

    if (showVoiceSheet) {
        VoiceAssistantSheet(
            voiceState = voiceState,
            onStartVoice = viewModel::startVoiceConversation,
            onStopVoice = viewModel::stopVoiceConversation,
            onQuickPrompt = viewModel::sendVoiceQuickPrompt,
            onDismiss = { showVoiceSheet = false }
        )
    }

    if (showShareSheet) {
        ShareAndSellSheet(
            sku = shareTargetSku,
            template = selectedTemplate,
            role = role,
            safetyBuffer = buyerShopConfig.safetyStockBuffer,
            inStockCount = skus.count { (it.currentBookStock - buyerShopConfig.safetyStockBuffer) > 0 },
            buildCaption = viewModel::buildSocialCaption,
            buildLink = viewModel::buildStorefrontLink,
            onOpenBuyerShopPreview = { skuId ->
                buyerPreviewInitialSkuId = skuId
                viewModel.initBuyerShopPreview(skuId)
                showBuyerShopPreview = true
            },
            onCopiedToast = viewModel::showMessage,
            onDismiss = { showShareSheet = false }
        )
    }

    if (showBuyerShopPreview) {
        BuyerShopPreviewSheet(
            template = selectedTemplate,
            config = buyerShopConfig,
            skus = skus,
            initialSkuId = buyerPreviewInitialSkuId,
            staffRole = role,
            messages = buyerChatMessages,
            isLoading = buyerChatLoading,
            onSendMessage = viewModel::sendBuyerChatMessage,
            onReserveOrder = viewModel::reserveFromBuyerShop,
            onDismiss = { showBuyerShopPreview = false }
        )
    }

    if (showCustomSkuDialog) {
        CustomSkuDialog(
            existingSku = editingSku,
            onSave = viewModel::saveCustomSku,
            onDismiss = { showCustomSkuDialog = false }
        )
    }

    if (showWorkspaceSwitcher) {
        WorkspaceSwitcherSheet(
            businesses = businesses,
            allBranches = allBranches,
            activeBusinessId = activeBusinessId,
            activeBranchId = activeBranchId,
            entitlements = planEntitlements,
            canCreate = role == UserRole.OWNER,
            onDismiss = { showWorkspaceSwitcher = false },
            onSelectWorkspace = { bizId, brId ->
                viewModel.selectWorkspace(bizId, brId)
                showWorkspaceSwitcher = false
            },
            onOpenNewBusiness = {
                showWorkspaceSwitcher = false
                showBusinessOnboarding = true
            },
            onOpenAddBranch = {
                showWorkspaceSwitcher = false
                showAddBranchDialog = true
            }
        )
    }

    if (showBusinessOnboarding) {
        BusinessOnboardingSheet(
            onDismiss = { showBusinessOnboarding = false },
            onCreateBusiness = viewModel::createNewBusiness
        )
    }

    if (showAddBranchDialog) {
        AddBranchDialog(
            businessName = activeBusiness?.name ?: selectedTemplate.depotName,
            onDismiss = { showAddBranchDialog = false },
            onCreateBranch = viewModel::createNewBranch
        )
    }

    ownerPinDialog?.let { pinState ->
        OwnerPinDialog(
            state = pinState,
            businessName = activeBusiness?.name ?: selectedTemplate.depotName,
            onSubmit = viewModel::submitOwnerPin,
            onDismiss = viewModel::dismissOwnerPinDialog
        )
    }

    val canUseVoice = role == UserRole.OWNER || role == UserRole.ATTENDANT || permissions.allowVoiceAssistant
    val isFullScreenCamera = currentRoute == ROUTE_SCAN_AUDIT

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp && !isFullScreenCamera

        Scaffold(
            contentWindowInsets = if (isFullScreenCamera) WindowInsets(0) else WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                if (!isFullScreenCamera) {
                    StockLensTopChrome(
                        currentRoute = currentRoute,
                        role = role,
                        ownerEmail = viewModel.ownerEmail,
                        activePlanLabel = subscriptionState.activePlan.badgeLabel,
                        hasOwnerPin = hasOwnerPin,
                        selectedTemplate = selectedTemplate,
                        activeBusinessName = activeBusiness?.name ?: selectedTemplate.depotName,
                        activeBranchName = activeBranch?.name.orEmpty(),
                        activeVerticalShortName = activeVerticalPack.shortName,
                        syncStatus = syncStatus,
                        canUseVoice = canUseVoice,
                        onSelectRole = viewModel::selectRole,
                        onOpenVoice = { showVoiceSheet = true },
                        onOpenManagerPermissions = { showPermissionsSheet = true },
                        onChangeOwnerPin = viewModel::openChangeOwnerPinDialog,
                        onOpenStorefront = { navigateTo(ROUTE_RESTOCK) },
                        onOpenWaybillIntake = { navigateTo(ROUTE_INTAKE) },
                        onOpenPlans = { navigateTo(ROUTE_PLANS) },
                        onBackToOverview = { navigateTo(ROUTE_COMMAND) },
                        onSelectTemplate = viewModel::selectTemplate,
                        onOpenWorkspaceSwitcher = { showWorkspaceSwitcher = true },
                        onSyncClick = viewModel::syncPendingNow,
                        onToggleOfflineSim = viewModel::toggleSimulatedOffline,
                        onResetDemo = viewModel::resetDemoData,
                        onSignOut = {
                            viewModel.stopVoiceConversation()
                            scope.launch { signOutCleanly(context) }
                        }
                    )
                }
            },
            bottomBar = {
                if (!useRail && !isFullScreenCamera) {
                    AppleBottomTabBar(
                        destinations = TabDestinations,
                        currentRoute = currentRoute,
                        role = role,
                        canAccess = ::canAccess,
                        onSelectRoute = ::navigateTo
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = if (isFullScreenCamera) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                }
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = PureWhite,
                        contentColor = InkPrimary,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        TabDestinations.forEach { dest ->
                            val isLocked = dest.route == ROUTE_PLANS && role != UserRole.OWNER
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = when {
                                            isLocked -> Icons.Filled.Lock
                                            selected -> dest.selectedIcon
                                            else -> dest.unselectedIcon
                                        },
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier
                                    .alpha(if (isLocked) 0.5f else 1f)
                                    .testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_COMMAND
                    ) {
                        composable(ROUTE_COMMAND) {
                            DashboardScreen(
                                role = role,
                                permissions = permissions,
                                metrics = metrics,
                                skus = skus,
                                auditLogs = auditLogs,
                                ledgerEntries = ledgerEntries,
                                buildShiftHandoverSummary = viewModel::buildShiftHandoverSummary,
                                onNavigateToScan = { navigateTo(ROUTE_SCAN_AUDIT) },
                                onNavigateToCounter = { action ->
                                    ledgerQuickAction = action
                                    navigateTo(ROUTE_COUNTER)
                                },
                                onNavigateToIntake = { navigateTo(ROUTE_INTAKE) },
                                onOpenStorefront = { navigateTo(ROUTE_RESTOCK) },
                                onOpenVoice = { showVoiceSheet = true },
                                onCopiedToast = viewModel::showMessage,
                                syncStatus = syncStatus
                            )
                        }
                        composable(ROUTE_SCAN_AUDIT) {
                            CameraAuditScreen(
                                role = role,
                                permissions = permissions,
                                skus = skus,
                                auditAiState = auditAiState,
                                gpsStamp = gpsStamp,
                                deviceStampId = viewModel.deviceStampId,
                                activeVerticalPack = activeVerticalPack,
                                isOnline = syncStatus.effectiveOnline,
                                onRunVisionCount = viewModel::runStockCountVision,
                                onRefreshGps = viewModel::refreshGpsStamp,
                                onOpenWaybillIntake = { navigateTo(ROUTE_INTAKE) },
                                onOpenVoice = { showVoiceSheet = true },
                                onClose = { navigateTo(ROUTE_COMMAND) },
                                onSubmitAudit = { skuId, aiCount, physCount, explanation, confidence, lightFlag, bmp, fallbackKey, reason, evidence ->
                                    viewModel.submitCameraAudit(
                                        skuId = skuId,
                                        aiDetectedCount = aiCount,
                                        confirmedPhysicalCount = physCount,
                                        aiExplanation = explanation,
                                        confidenceScore = confidence,
                                        lightingFlag = lightFlag,
                                        imageBitmap = bmp,
                                        fallbackDrawableKey = fallbackKey,
                                        varianceReason = reason,
                                        voiceNoteOrEvidence = evidence
                                    )
                                }
                            )
                        }
                        composable(ROUTE_INTAKE) {
                            IntakeTriageScreen(
                                role = role,
                                permissions = permissions,
                                template = selectedTemplate,
                                skus = skus,
                                intakeRecords = intakeRecords,
                                supplierReliabilities = supplierReliabilities,
                                waybillAiState = waybillAiState,
                                supplierAiEvalState = supplierAiEvalState,
                                onRunWaybillOcr = viewModel::runWaybillOcr,
                                onUpdateCounterPrice = viewModel::updateCounterPrice,
                                onSubmitIntake = viewModel::submitIntakeRecord,
                                onReleaseQuarantine = viewModel::releaseQuarantinedIntake,
                                onEvaluateSupplierAi = viewModel::evaluateSupplierWithAi,
                                onClearSupplierAiEval = viewModel::clearSupplierAiEval
                            )
                        }
                        composable(ROUTE_COUNTER) {
                            CounterSalesScreen(
                                role = role,
                                permissions = permissions,
                                skus = skus,
                                ledgerEntries = ledgerEntries,
                                customers = creditCustomers,
                                lastSaleReceipt = lastSaleReceipt,
                                initialQuickAction = ledgerQuickAction,
                                onConsumeQuickAction = { ledgerQuickAction = null },
                                onDismissReceipt = viewModel::dismissLastSaleReceipt,
                                onShareSku = { sku ->
                                    shareTargetSku = sku
                                    showShareSheet = true
                                },
                                onSubmitSale = viewModel::submitCounterSale,
                                onRecordRepayment = viewModel::recordCreditRepayment,
                                onQuickReceiveStock = viewModel::submitQuickReceiveStock,
                                onOpenAddItem = {
                                    editingSku = null
                                    showCustomSkuDialog = true
                                },
                                onNavigateToIntake = { navigateTo(ROUTE_INTAKE) },
                                buildWhatsAppReminder = viewModel::buildWhatsAppCreditReminder,
                                onOpenVoice = { showVoiceSheet = true },
                                onCopiedToast = viewModel::showMessage
                            )
                        }
                        composable(ROUTE_RESTOCK) {
                            RestockScreen(
                                role = role,
                                permissions = permissions,
                                template = selectedTemplate,
                                skus = skus,
                                supplierReliabilities = supplierReliabilities,
                                buyerShopConfig = buyerShopConfig,
                                buildWhatsAppOrder = viewModel::buildWhatsAppRestockOrder,
                                onOpenShareSheet = { sku ->
                                    shareTargetSku = sku
                                    showShareSheet = true
                                },
                                onOpenBuyerShopPreview = { skuId ->
                                    buyerPreviewInitialSkuId = skuId
                                    viewModel.initBuyerShopPreview(skuId)
                                    showBuyerShopPreview = true
                                },
                                onOpenCustomSkuDialog = { sku ->
                                    editingSku = sku
                                    showCustomSkuDialog = true
                                },
                                onToggleAiShopAgent = viewModel::toggleAiShopAgent,
                                onAdjustSafetyBuffer = viewModel::adjustSafetyStockBuffer,
                                onTogglePriceFloorLock = viewModel::togglePriceFloorLock,
                                onToggleCreditEscalation = viewModel::toggleCreditEscalation,
                                onToggleDepartment = viewModel::toggleDepartment,
                                onCopiedToast = viewModel::showMessage
                            )
                        }
                        composable(ROUTE_PLANS) {
                            PlansScreen(
                                subscriptionState = subscriptionState,
                                comingSoonFeatures = comingSoonFeatures,
                                onBack = { navigateTo(ROUTE_COMMAND) },
                                onSelectBillingCycle = viewModel::setBillingCycle,
                                onActivatePlan = viewModel::activatePlan,
                                onToggleNotifyFeature = viewModel::toggleFeatureNotifyMe,
                                entitlements = planEntitlements,
                                totalBusinessesCount = businesses.size.coerceAtLeast(1),
                                activeBusinessBranchesCount = allBranches.count { it.businessId == activeBusinessId }.coerceAtLeast(1),
                                totalBranchesCount = allBranches.size.coerceAtLeast(1),
                                activeBusinessName = activeBusiness?.name.orEmpty()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppleBottomTabBar(
    destinations: List<NavDestinationItem>,
    currentRoute: String?,
    role: UserRole,
    canAccess: (String) -> Boolean,
    onSelectRoute: (String) -> Unit
) {
    Surface(
        color = PureWhite.copy(alpha = 0.96f),
        contentColor = InkPrimary
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 1.dp, color = HairlineOutline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                destinations.forEach { dest ->
                    val isPlansLocked = dest.route == ROUTE_PLANS && role != UserRole.OWNER
                    val isRestricted = !isPlansLocked && !canAccess(dest.route)
                    val selected = currentRoute == dest.route
                    val tint = when {
                        selected -> CobaltPrimary
                        else -> InkSecondary
                    }
                    val itemAlpha = if (isPlansLocked || isRestricted) 0.5f else 1f

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .alpha(itemAlpha)
                            .clickable { onSelectRoute(dest.route) }
                            .padding(vertical = 6.dp)
                            .testTag(dest.testTag),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = when {
                                isPlansLocked -> Icons.Filled.Lock
                                selected -> dest.selectedIcon
                                else -> dest.unselectedIcon
                            },
                            contentDescription = if (isPlansLocked) "${dest.label} (Owner PIN required)" else dest.label,
                            tint = tint,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = dest.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = tint,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnerPinDialog(
    state: OwnerPinDialogState,
    businessName: String,
    onSubmit: (pin: String, confirmPin: String) -> Unit,
    onDismiss: () -> Unit
) {
    var pinInput by remember(state.mode) { mutableStateOf("") }
    var confirmPinInput by remember(state.mode) { mutableStateOf("") }
    val isCreating = state.mode == OwnerPinDialogMode.CREATE_BEFORE_STAFF_LOCK ||
        state.mode == OwnerPinDialogMode.CHANGE_PIN

    val title = when (state.mode) {
        OwnerPinDialogMode.CREATE_BEFORE_STAFF_LOCK -> "Set Owner PIN Before Handover"
        OwnerPinDialogMode.UNLOCK_OWNER -> "Enter Owner PIN"
        OwnerPinDialogMode.CHANGE_PIN -> "Set / Change Owner PIN"
    }
    val scopeSuffix = if (businessName.isNotBlank()) " ($businessName)" else ""
    val subtitle = when (state.mode) {
        OwnerPinDialogMode.CREATE_BEFORE_STAFF_LOCK ->
            "Create a 4–6 digit PIN$scopeSuffix so staff in ${state.pendingTargetRole?.label ?: "Staff"} View cannot unlock Owner Mode."
        OwnerPinDialogMode.UNLOCK_OWNER ->
            "Verify your Owner PIN$scopeSuffix to view cost prices, margins, plans, and Manager controls."
        OwnerPinDialogMode.CHANGE_PIN ->
            "Choose a 4–6 digit numeric PIN$scopeSuffix to protect Owner Mode on shared devices."
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = { Text(title, color = InkPrimary) },
        text = {
            Column(
                modifier = Modifier.imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { pinInput = it.filter(Char::isDigit).take(6) },
                    label = { Text(if (isCreating) "New Owner PIN (4–6 digits)" else "Owner PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("owner_pin_input")
                )
                if (isCreating) {
                    OutlinedTextField(
                        value = confirmPinInput,
                        onValueChange = { confirmPinInput = it.filter(Char::isDigit).take(6) },
                        label = { Text("Confirm Owner PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("owner_pin_confirm_input")
                    )
                }
                if (!state.errorMessage.isNullOrBlank()) {
                    Text(
                        text = state.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = CrimsonAlert,
                        modifier = Modifier.testTag("owner_pin_error_text")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(pinInput, confirmPinInput) },
                colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary, contentColor = PureWhite),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("owner_pin_submit_button")
            ) {
                Text(if (isCreating) "Save PIN" else "Unlock")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}
