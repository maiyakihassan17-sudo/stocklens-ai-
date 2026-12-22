package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PriceChange
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.IntakeRecordEntity
import com.example.data.local.SkuEntity
import com.example.data.model.AiOperationState
import com.example.data.model.ComplianceStatus
import com.example.data.model.IndustryTemplate
import com.example.data.model.ManagerPermissions
import com.example.data.model.SupplierAiEvaluation
import com.example.data.model.SupplierReliabilitySummary
import com.example.data.model.SupplierSortOrder
import com.example.data.model.SupplierTier
import com.example.data.model.UserRole
import com.example.data.model.WaybillOcrResult
import com.example.ui.components.CameraOrUploadCaptureCard
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.DeepSlateNavy
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.FieldCanvas
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnCrimsonContainer
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.OnSafetyAmberContainer
import com.example.ui.theme.OnWarningContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SafetyAmber
import com.example.ui.theme.SafetyAmberContainer
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.WarningContainer
import com.example.ui.theme.WarningGold
import com.example.util.BitmapHelper
import com.example.util.ComplianceValidator
import com.example.util.NairaFormatter
import com.example.util.ShareHelper
import kotlin.math.ceil

@Composable
fun IntakeTriageScreen(
    role: UserRole,
    permissions: ManagerPermissions,
    template: IndustryTemplate,
    skus: List<SkuEntity>,
    intakeRecords: List<IntakeRecordEntity>,
    supplierReliabilities: List<SupplierReliabilitySummary>,
    waybillAiState: AiOperationState<WaybillOcrResult>,
    supplierAiEvalState: AiOperationState<SupplierAiEvaluation>,
    onRunWaybillOcr: (Bitmap) -> Unit,
    onUpdateCounterPrice: (String, Double) -> Unit,
    onSubmitIntake: (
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
    ) -> Unit,
    onReleaseQuarantine: (IntakeRecordEntity) -> Unit,
    onEvaluateSupplierAi: (SupplierReliabilitySummary) -> Unit,
    onClearSupplierAiEval: () -> Unit
) {
    val context = LocalContext.current
    val isAttendantBlind = role == UserRole.ATTENDANT
    val canUpdatePrices = role == UserRole.OWNER || (role == UserRole.MANAGER && permissions.allowPriceUpdates)
    val canReleaseQuarantine = role == UserRole.OWNER || (role == UserRole.MANAGER && permissions.allowQuarantineOverride)
    val canSeeFinancials = role == UserRole.OWNER || (role == UserRole.MANAGER && permissions.viewFinancialValues)

    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var matchedSku by remember(skus) { mutableStateOf(skus.firstOrNull()) }
    var skuDropdownOpen by remember { mutableStateOf(false) }

    var supplierName by remember { mutableStateOf("") }
    var waybillNumber by remember { mutableStateOf("") }
    var itemDescription by remember { mutableStateOf("") }
    var quantityText by remember { mutableStateOf("20") }
    var orderedQuantityText by remember { mutableStateOf("20") }
    var orderedManuallyEdited by remember { mutableStateOf(false) }
    var deliveredOnTime by remember { mutableStateOf(true) }
    var deliveryHoursText by remember { mutableStateOf("6") }
    var invoiceMatched by remember { mutableStateOf(true) }
    var unitCostText by remember { mutableStateOf("") }
    var batchNumber by remember { mutableStateOf("") }
    var expiryDateIso by remember { mutableStateOf("") }
    var nafdacNumber by remember { mutableStateOf("") }
    var sonStandard by remember { mutableStateOf("") }
    var applySuggestedPrice by remember { mutableStateOf(false) }
    var showLookupDialog by remember { mutableStateOf(false) }

    var supplierSearchQuery by remember { mutableStateOf("") }
    var supplierSortOrder by remember { mutableStateOf(SupplierSortOrder.RELIABILITY_DESC) }

    LaunchedEffect(skus) {
        if (matchedSku == null || skus.none { it.id == matchedSku?.id }) {
            matchedSku = skus.firstOrNull()
            matchedSku?.let {
                if (itemDescription.isBlank()) itemDescription = it.name
                if (unitCostText.isBlank()) unitCostText = it.costPriceNaira.toInt().toString()
            }
        }
    }

    LaunchedEffect(waybillAiState) {
        if (waybillAiState is AiOperationState.Success) {
            val res = waybillAiState.data
            supplierName = res.supplierName
            waybillNumber = res.waybillNumber
            itemDescription = res.itemDescription
            quantityText = res.quantity.toString()
            if (!orderedManuallyEdited) {
                orderedQuantityText = res.quantity.toString()
            }
            unitCostText = if (res.unitCostNaira > 0) res.unitCostNaira.toInt().toString() else ""
            batchNumber = res.batchNumber
            expiryDateIso = res.expiryDateIso
            nafdacNumber = res.nafdacNumber
            sonStandard = res.sonStandard

            val hint = res.itemDescription.lowercase()
            val match = skus.firstOrNull { sku ->
                val tokens = sku.name.lowercase().split(" ").filter { it.length >= 4 }
                tokens.any { it in hint }
            }
            if (match != null) {
                matchedSku = match
            }
        }
    }

    val parsedCost = (unitCostText.toDoubleOrNull() ?: (matchedSku?.costPriceNaira ?: 0.0)).coerceAtLeast(0.0)
    val parsedQty = quantityText.toIntOrNull() ?: 0
    val parsedOrderedQty = orderedQuantityText.toIntOrNull() ?: 0
    val parsedDeliveryHours = deliveryHoursText.toIntOrNull()?.coerceIn(0, 720) ?: 6
    val intakeFormValid = parsedQty in 1..1_000_000 &&
        parsedOrderedQty in 1..1_000_000 &&
        (matchedSku != null || itemDescription.trim().isNotEmpty())
    val qtyMismatch = parsedQty > 0 && parsedOrderedQty > 0 && parsedQty != parsedOrderedQty
    val effectiveInvoiceMatched = invoiceMatched && !qtyMismatch
    val prevCost = matchedSku?.costPriceNaira ?: parsedCost
    val marginFloor = matchedSku?.marginPercentFloor ?: 12.0
    val recommendedMinSell = ceil((parsedCost / (1.0 - marginFloor / 100.0)) / 50.0) * 50.0
    val currentSell = matchedSku?.sellingPriceNaira ?: recommendedMinSell
    val isPriceJumpAlert = parsedCost > prevCost && recommendedMinSell > currentSell * 0.98

    val isPharmaOrFood = template == IndustryTemplate.PHARMACY ||
        template == IndustryTemplate.BEVERAGE ||
        template == IndustryTemplate.FMCG
    val nafdacValid = ComplianceValidator.isNafdacFormatValid(nafdacNumber)
    val sonValid = ComplianceValidator.isSonFormatValid(sonStandard)
    val nearExpiry = ComplianceValidator.isNearExpiry(expiryDateIso, 90)
    val missingRegWarning = when {
        isPharmaOrFood && !nafdacValid -> "NAFDAC number missing or invalid format (e.g. NAFDAC A4-1029)."
        !isPharmaOrFood && !sonValid && !nafdacValid -> "SON / NIS standard code missing (e.g. SON NIS 444-1:2018)."
        else -> null
    }

    val filteredSuppliers = remember(supplierReliabilities, supplierSearchQuery, supplierSortOrder) {
        val q = supplierSearchQuery.trim().lowercase()
        val matched = if (q.isBlank()) {
            supplierReliabilities
        } else {
            supplierReliabilities.filter { it.supplierName.lowercase().contains(q) }
        }
        when (supplierSortOrder) {
            SupplierSortOrder.RELIABILITY_DESC -> matched.sortedByDescending { it.overallScore }
            SupplierSortOrder.DELIVERY_SPEED_DESC -> matched.sortedWith(
                compareByDescending<SupplierReliabilitySummary> { it.deliverySpeedScore }
                    .thenBy { it.avgDeliveryHours }
            )
            SupplierSortOrder.INVOICE_ACCURACY_DESC -> matched.sortedByDescending { it.invoiceAccuracyScore }
        }
    }

    if (showLookupDialog) {
        AlertDialog(
            onDismissRequest = { showLookupDialog = false },
            containerColor = PureWhite,
            title = { Text("NAFDAC / SON Verification Aid") },
            text = {
                Text(
                    "StockLens is a Merchant Intake Verification Aid — not an official government certification.\n\n" +
                        "• For Drugs, Food & Beverages: verify the NAFDAC Reg No. (e.g. A4-1029) on the NAFDAC Greenbook portal.\n" +
                        "• For Cement, Steel, Cables & Tiles: verify the SON NIS / SONCAP code on SON's portal."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLookupDialog = false
                        ShareHelper.openOfficialLookupGuidance(context, isPharmaOrFood)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary, contentColor = PureWhite),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isPharmaOrFood) "Open NAFDAC Portal" else "Open SON Portal")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showLookupDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Close")
                }
            }
        )
    }

    if (supplierAiEvalState !is AiOperationState.Idle) {
        AlertDialog(
            onDismissRequest = onClearSupplierAiEval,
            containerColor = PureWhite,
            title = {
                val titleText = when (supplierAiEvalState) {
                    is AiOperationState.Success -> supplierAiEvalState.data.supplierName
                    is AiOperationState.Loading -> "Supplier AI Review"
                    is AiOperationState.Error -> "Supplier Review Unavailable"
                    AiOperationState.Idle -> ""
                }
                Text(titleText, color = DeepSlateNavy)
            },
            text = {
                when (supplierAiEvalState) {
                    is AiOperationState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = SafetyAmber, modifier = Modifier.size(26.dp))
                            Text(
                                text = "Evaluating delivery speed, quantity variances, and invoice accuracy...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = DeepSlateNavy
                            )
                        }
                    }
                    is AiOperationState.Success -> {
                        val eval = supplierAiEvalState.data
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                color = SafetyAmberContainer,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = eval.recommendedAction,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = OnSafetyAmberContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Delivery Speed", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                                Text(eval.deliveryAssessment, style = MaterialTheme.typography.bodySmall, color = DeepSlateNavy)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Invoice & Compliance", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                                Text(eval.invoiceAssessment, style = MaterialTheme.typography.bodySmall, color = DeepSlateNavy)
                            }
                            Surface(
                                color = FieldCanvas,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Next Waybill Rule: ${eval.calibrationNote}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = DeepSlateNavy,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                    is AiOperationState.Error -> {
                        Text(
                            text = supplierAiEvalState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnCrimsonContainer
                        )
                    }
                    AiOperationState.Idle -> Unit
                }
            },
            confirmButton = {
                Button(
                    onClick = onClearSupplierAiEval,
                    colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary, contentColor = PureWhite),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Close")
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            CameraOrUploadCaptureCard(
                title = if (isAttendantBlind) "Blind Waybill Intake (Qty Only)" else "Supplier Waybill & Label Scan",
                subtitle = if (isAttendantBlind) {
                    "Log physical delivery counts cleanly. Unit costs and prices remain hidden."
                } else {
                    "Extract quantities, unit cost, and NAFDAC/SON details from delivery notes"
                },
                capturedBitmap = capturedBitmap,
                sampleButtons = listOf("Supplier Waybill" to R.drawable.img_sample_waybill),
                onBitmapCaptured = { bmp, _ -> capturedBitmap = bmp },
                onUseSampleDrawable = { resId, _ ->
                    BitmapHelper.decodeScaledBitmapFromResource(context, resId)?.let {
                        capturedBitmap = it
                    }
                },
                analyzeButtonText = "Read Waybill Details",
                isAnalyzing = waybillAiState is AiOperationState.Loading,
                onAnalyzeClick = { capturedBitmap?.let { onRunWaybillOcr(it) } },
                testTagPrefix = "intake"
            )
        }

        when (waybillAiState) {
            is AiOperationState.Loading -> {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, SubtleBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = SafetyAmber, modifier = Modifier.size(28.dp))
                            Text(
                                text = "Reading waybill line items, Naira unit costs, batch & SON/NAFDAC codes...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = DeepSlateNavy
                            )
                        }
                    }
                }
            }
            is AiOperationState.Error -> {
                item {
                    Surface(
                        color = CrimsonContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = waybillAiState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = OnCrimsonContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
            is AiOperationState.Success -> {
                item {
                    Surface(
                        color = EmeraldContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("intake_ocr_success_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = OnEmeraldContainer)
                            Text(
                                text = "Waybill extracted (${waybillAiState.data.ocrConfidence}% confidence) • Review alerts below",
                                style = MaterialTheme.typography.labelMedium,
                                color = OnEmeraldContainer
                            )
                        }
                    }
                }
            }
            AiOperationState.Idle -> Unit
        }

        // Replacement-Cost Shield Card
        if (isPriceJumpAlert && canSeeFinancials) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CrimsonContainer),
                    border = BorderStroke(1.5.dp, CrimsonAlert),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("replacement_cost_shield_alert")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, tint = OnCrimsonContainer)
                            Text(
                                text = "Supplier Price Increase Alert",
                                style = MaterialTheme.typography.titleSmall,
                                color = OnCrimsonContainer,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "New cost ${NairaFormatter.format(parsedCost)} exceeds previous ${NairaFormatter.format(prevCost)}. " +
                                "Recommended minimum selling price: ${NairaFormatter.format(recommendedMinSell)} (currently ${NairaFormatter.format(currentSell)}).",
                            style = MaterialTheme.typography.bodySmall,
                            color = OnCrimsonContainer
                        )
                        if (canUpdatePrices) {
                            Button(
                                onClick = {
                                    applySuggestedPrice = true
                                    matchedSku?.let { onUpdateCounterPrice(it.id, recommendedMinSell) }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CobaltPrimary,
                                    contentColor = PureWhite
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("update_counter_price_button")
                            ) {
                                Icon(Icons.Filled.PriceChange, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Update Selling Price to ${NairaFormatter.format(recommendedMinSell)}")
                            }
                        } else {
                            Text(
                                text = "Notify the Store Owner to review counter selling prices.",
                                style = MaterialTheme.typography.labelSmall,
                                color = OnCrimsonContainer
                            )
                        }
                    }
                }
            }
        }

        // Compliance & Expiry Triage Aid Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, SubtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Shield, contentDescription = null, tint = DeepSlateNavy)
                            Text(
                                text = "NAFDAC / SON Compliance Triage",
                                style = MaterialTheme.typography.titleSmall,
                                color = DeepSlateNavy
                            )
                        }
                        TextButton(
                            onClick = { showLookupDialog = true },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("compliance_lookup_guide_button")
                        ) {
                            Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Lookup Aid")
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Merchant Intake Verification Aid (not official NAFDAC/SON certification).",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(8.dp)
                        )
                    }

                    if (missingRegWarning != null) {
                        Surface(
                            color = WarningContainer,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Warning, contentDescription = null, tint = OnWarningContainer)
                                Text(
                                    text = missingRegWarning,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OnWarningContainer
                                )
                            }
                        }
                    }

                    if (nearExpiry) {
                        Surface(
                            color = CrimsonContainer,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "FEFO Expiry Alert: Batch expires within 90 days ($expiryDateIso). Consider quarantining or front-shelf discounting.",
                                style = MaterialTheme.typography.bodySmall,
                                color = OnCrimsonContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    // Editable Intake Fields
                    Box {
                        OutlinedButton(
                            onClick = { skuDropdownOpen = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = matchedSku?.let { "Match Catalog SKU: ${it.name}" } ?: "Match Catalog SKU",
                                modifier = Modifier.weight(1f),
                                color = DeepSlateNavy
                            )
                            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                        }
                        DropdownMenu(
                            expanded = skuDropdownOpen,
                            onDismissRequest = { skuDropdownOpen = false }
                        ) {
                            skus.forEach { sku ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (canSeeFinancials) {
                                                "${sku.name} (Prev Cost: ${NairaFormatter.format(sku.costPriceNaira)})"
                                            } else {
                                                "${sku.name} (${sku.retailUnitName})"
                                            }
                                        )
                                    },
                                    onClick = {
                                        matchedSku = sku
                                        if (itemDescription.isBlank()) itemDescription = sku.name
                                        if (canSeeFinancials && unitCostText.isBlank()) {
                                            unitCostText = sku.costPriceNaira.toInt().toString()
                                        }
                                        skuDropdownOpen = false
                                    }
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = supplierName,
                            onValueChange = { supplierName = it.take(160) },
                            label = { Text("Supplier Name") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("intake_supplier_input")
                        )
                        OutlinedTextField(
                            value = waybillNumber,
                            onValueChange = { waybillNumber = it.take(80) },
                            label = { Text("Waybill #") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = itemDescription,
                        onValueChange = { itemDescription = it.take(200) },
                        label = { Text("Item Description") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = quantityText,
                            onValueChange = { input ->
                                val clean = input.filter { c -> c.isDigit() }.take(6)
                                quantityText = clean
                                if (!orderedManuallyEdited) {
                                    orderedQuantityText = clean
                                }
                            },
                            label = { Text("Qty Received") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("intake_qty_input")
                        )
                        OutlinedTextField(
                            value = orderedQuantityText,
                            onValueChange = { input ->
                                orderedManuallyEdited = true
                                orderedQuantityText = input.filter { c -> c.isDigit() }.take(6)
                            },
                            label = { Text("Ordered Qty") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("intake_ordered_qty_input")
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (canSeeFinancials) {
                            OutlinedTextField(
                                value = unitCostText,
                                onValueChange = { unitCostText = it.filter { c -> c.isDigit() || c == '.' }.take(12) },
                                label = { Text("Unit Cost (₦)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1.2f)
                                    .testTag("intake_cost_input")
                            )
                        }
                        OutlinedTextField(
                            value = deliveryHoursText,
                            onValueChange = { deliveryHoursText = it.filter { c -> c.isDigit() }.take(3) },
                            label = { Text("Lead Time (hrs)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("intake_delivery_hours_input")
                        )
                    }

                    // Delivery Speed & Invoice Accuracy Selectors
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Delivery Speed & Invoice Check",
                            style = MaterialTheme.typography.labelMedium,
                            color = DeepSlateNavy
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = deliveredOnTime,
                                onClick = { deliveredOnTime = true },
                                label = { Text("On-Time") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldContainer,
                                    selectedLabelColor = OnEmeraldContainer
                                ),
                                modifier = Modifier.testTag("intake_ontime_chip")
                            )
                            FilterChip(
                                selected = !deliveredOnTime,
                                onClick = { deliveredOnTime = false },
                                label = { Text("Delayed") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = WarningContainer,
                                    selectedLabelColor = OnWarningContainer
                                ),
                                modifier = Modifier.testTag("intake_delayed_chip")
                            )
                            FilterChip(
                                selected = effectiveInvoiceMatched,
                                onClick = { invoiceMatched = true },
                                label = { Text("Invoice Match") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldContainer,
                                    selectedLabelColor = OnEmeraldContainer
                                ),
                                modifier = Modifier.testTag("intake_invoice_match_chip")
                            )
                            FilterChip(
                                selected = !effectiveInvoiceMatched,
                                onClick = { invoiceMatched = false },
                                label = { Text("Discrepancy") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CrimsonContainer,
                                    selectedLabelColor = OnCrimsonContainer
                                ),
                                modifier = Modifier.testTag("intake_invoice_discrepancy_chip")
                            )
                        }
                        if (qtyMismatch) {
                            Surface(
                                color = CrimsonContainer,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Quantity mismatch: received $parsedQty vs ordered $parsedOrderedQty units (affects supplier invoice accuracy).",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OnCrimsonContainer,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = batchNumber,
                            onValueChange = { batchNumber = it.take(80) },
                            label = { Text("Batch / Lot #") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = expiryDateIso,
                            onValueChange = { expiryDateIso = it.take(10) },
                            label = { Text("Expiry (YYYY-MM-DD)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = nafdacNumber,
                            onValueChange = { nafdacNumber = it.take(60) },
                            label = { Text("NAFDAC Reg #") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = sonStandard,
                            onValueChange = { sonStandard = it.take(80) },
                            label = { Text("SON / NIS Code") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (!intakeFormValid) {
                        Text(
                            text = "Enter valid received & ordered quantities (1–1,000,000) and select an item or description.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CrimsonAlert
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onSubmitIntake(
                                    supplierName,
                                    waybillNumber,
                                    matchedSku?.id,
                                    itemDescription,
                                    parsedQty,
                                    parsedOrderedQty,
                                    deliveredOnTime,
                                    parsedDeliveryHours,
                                    effectiveInvoiceMatched,
                                    parsedCost,
                                    batchNumber,
                                    expiryDateIso,
                                    nafdacNumber,
                                    sonStandard,
                                    ComplianceStatus.QUARANTINED,
                                    missingRegWarning ?: if (nearExpiry) "Near-expiry FEFO quarantine" else "Quarantined for inspection",
                                    nearExpiry,
                                    applySuggestedPrice
                                )
                            },
                            enabled = intakeFormValid,
                            border = BorderStroke(1.dp, CrimsonAlert),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonAlert),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("quarantine_intake_button")
                        ) {
                            Text("Quarantine")
                        }

                        Button(
                            onClick = {
                                onSubmitIntake(
                                    supplierName,
                                    waybillNumber,
                                    matchedSku?.id,
                                    itemDescription,
                                    parsedQty,
                                    parsedOrderedQty,
                                    deliveredOnTime,
                                    parsedDeliveryHours,
                                    effectiveInvoiceMatched,
                                    parsedCost,
                                    batchNumber,
                                    expiryDateIso,
                                    nafdacNumber,
                                    sonStandard,
                                    ComplianceStatus.CLEARED,
                                    missingRegWarning ?: "Intake verified & cleared",
                                    nearExpiry,
                                    applySuggestedPrice
                                )
                            },
                            enabled = intakeFormValid,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldVerified,
                                contentColor = PureWhite
                            ),
                            modifier = Modifier
                                .weight(1.3f)
                                .heightIn(min = 50.dp)
                                .testTag("clear_intake_button")
                        ) {
                            Text("Mark Cleared & Add")
                        }
                    }
                }
            }
        }

        // Supplier Reliability Scorecard (Delivery Speed + Invoice Accuracy)
        if (supplierReliabilities.isNotEmpty()) {
            item {
                val avgOverall = supplierReliabilities.map { it.overallScore }.average().toInt()
                Card(
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, SubtleBorder),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("supplier_trust_scorecard")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Supplier Reliability Score",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = DeepSlateNavy
                                )
                                Text(
                                    text = "50% delivery speed • 50% invoice accuracy",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                            Surface(
                                color = if (avgOverall >= 80) EmeraldContainer else WarningContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "Avg $avgOverall/100",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (avgOverall >= 80) OnEmeraldContainer else OnWarningContainer,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = supplierSearchQuery,
                            onValueChange = { supplierSearchQuery = it },
                            placeholder = { Text("Search suppliers...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("supplier_search_input")
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SupplierSortOrder.entries.forEach { order ->
                                FilterChip(
                                    selected = supplierSortOrder == order,
                                    onClick = { supplierSortOrder = order },
                                    label = { Text(order.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SafetyAmberContainer,
                                        selectedLabelColor = OnSafetyAmberContainer
                                    ),
                                    modifier = Modifier.testTag("supplier_sort_${order.name.lowercase()}")
                                )
                            }
                        }

                        if (filteredSuppliers.isEmpty()) {
                            Text(
                                text = "No suppliers match \"$supplierSearchQuery\".",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        } else {
                            filteredSuppliers.forEach { summary ->
                                val (tierContainer, tierInk) = when (summary.tier) {
                                    SupplierTier.PREFERRED -> EmeraldContainer to OnEmeraldContainer
                                    SupplierTier.RELIABLE -> WarningContainer to OnWarningContainer
                                    SupplierTier.AT_RISK -> CrimsonContainer to OnCrimsonContainer
                                }
                                val scoreColor = when (summary.tier) {
                                    SupplierTier.PREFERRED -> EmeraldVerified
                                    SupplierTier.RELIABLE -> WarningGold
                                    SupplierTier.AT_RISK -> CrimsonAlert
                                }
                                val safeTag = summary.supplierName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')

                                Surface(
                                    color = FieldCanvas,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, SubtleBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("supplier_card_$safeTag")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = summary.supplierName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = DeepSlateNavy,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${summary.totalDeliveries} delivery(ies) • ${summary.clearedDeliveries} cleared",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = InkSecondary
                                                )
                                            }
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    color = tierContainer,
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        text = summary.tier.label,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = tierInk,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                    )
                                                }
                                                Text(
                                                    text = "${summary.overallScore}/100",
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontFamily = JetBrainsMonoFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    color = scoreColor
                                                )
                                            }
                                        }

                                        // Delivery Speed Sub-score
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "Delivery Speed (${summary.onTimePercent}% on-time • ${summary.avgDeliveryHours}h avg)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = InkSecondary
                                                )
                                                Text(
                                                    text = "${summary.deliverySpeedScore}%",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = JetBrainsMonoFontFamily,
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    color = DeepSlateNavy
                                                )
                                            }
                                            LinearProgressIndicator(
                                                progress = { (summary.deliverySpeedScore / 100f).coerceIn(0f, 1f) },
                                                color = if (summary.deliverySpeedScore >= 80) EmeraldVerified else if (summary.deliverySpeedScore >= 60) WarningGold else CrimsonAlert,
                                                trackColor = PureWhite,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(6.dp)
                                                    .clip(RoundedCornerShape(50))
                                            )
                                        }

                                        // Invoice Accuracy Sub-score
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "Invoice Accuracy (${summary.clearedDeliveries}/${summary.totalDeliveries} compliant)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = InkSecondary
                                                )
                                                Text(
                                                    text = "${summary.invoiceAccuracyPercent}%",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = JetBrainsMonoFontFamily,
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    color = DeepSlateNavy
                                                )
                                            }
                                            LinearProgressIndicator(
                                                progress = { (summary.invoiceAccuracyScore / 100f).coerceIn(0f, 1f) },
                                                color = if (summary.invoiceAccuracyScore >= 80) EmeraldVerified else if (summary.invoiceAccuracyScore >= 60) WarningGold else CrimsonAlert,
                                                trackColor = PureWhite,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(6.dp)
                                                    .clip(RoundedCornerShape(50))
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = { onEvaluateSupplierAi(summary) },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("supplier_ai_review_$safeTag")
                                        ) {
                                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("AI Supplier Review")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recent Intake History
        item {
            Text(
                text = "Recent Intake & Triage Log",
                style = MaterialTheme.typography.titleMedium,
                color = DeepSlateNavy
            )
        }

        items(intakeRecords, key = { it.id }) { rec ->
            val isQuarantined = rec.complianceStatus == ComplianceStatus.QUARANTINED.name
            val ordered = rec.orderedQuantity.coerceAtLeast(1)
            val invoiceOk = rec.invoiceMatched && rec.quantityAdded == ordered
            Card(
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, if (isQuarantined) CrimsonAlert.copy(alpha = 0.5f) else SubtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${rec.itemDescription} (+${rec.quantityAdded})",
                            style = MaterialTheme.typography.titleSmall,
                            color = DeepSlateNavy,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            color = if (isQuarantined) CrimsonContainer else EmeraldContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = if (isQuarantined) "QUARANTINED" else "CLEARED",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isQuarantined) OnCrimsonContainer else OnEmeraldContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = if (canSeeFinancials) {
                            "${rec.supplierName} • WB: ${rec.waybillNumber} • Cost: ${NairaFormatter.format(rec.unitCostNaira)}"
                        } else {
                            "${rec.supplierName} • WB: ${rec.waybillNumber}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = if (rec.deliveredOnTime) EmeraldContainer else WarningContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = if (rec.deliveredOnTime) "On-time (${rec.deliveryHours}h)" else "Delayed (${rec.deliveryHours}h)",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (rec.deliveredOnTime) OnEmeraldContainer else OnWarningContainer,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                        Surface(
                            color = if (invoiceOk) EmeraldContainer else CrimsonContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = if (invoiceOk) {
                                    "Invoice Match (${rec.quantityAdded}/$ordered)"
                                } else {
                                    "Invoice Issue (${rec.quantityAdded}/$ordered)"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (invoiceOk) OnEmeraldContainer else OnCrimsonContainer,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (canSeeFinancials && rec.priceJumpPercent > 1.0) {
                        Surface(
                            color = SafetyAmberContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "Cost Jump +${String.format("%.1f", rec.priceJumpPercent)}% • Min Sell: ${NairaFormatter.format(rec.recommendedMinSellPriceNaira)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = OnSafetyAmberContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = rec.complianceNotes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isQuarantined && canReleaseQuarantine) {
                        HorizontalDivider(color = SubtleBorder)
                        OutlinedButton(
                            onClick = { onReleaseQuarantine(rec) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Release Batch to Stock")
                        }
                    }
                }
            }
        }
    }
}
