package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CreditCustomerEntity
import com.example.data.local.SkuEntity
import com.example.data.local.StockLedgerEntity
import com.example.data.model.LedgerEventType
import com.example.data.model.LedgerStatusFilter
import com.example.data.model.ManagerPermissions
import com.example.data.model.PaymentMethod
import com.example.data.model.UserRole
import com.example.ui.components.AppleSegmentedControl
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.OnCobaltContainer
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.OnWarningContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceLow
import com.example.ui.theme.WarningContainer
import com.example.util.NairaFormatter
import com.example.util.ShareHelper
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CounterSalesScreen(
    role: UserRole,
    permissions: ManagerPermissions,
    skus: List<SkuEntity>,
    ledgerEntries: List<StockLedgerEntity>,
    customers: List<CreditCustomerEntity>,
    lastSaleReceipt: String?,
    initialQuickAction: String? = null,
    onConsumeQuickAction: () -> Unit = {},
    onDismissReceipt: () -> Unit,
    onShareSku: (SkuEntity) -> Unit,
    onSubmitSale: (
        skuId: String,
        inputQuantity: Int,
        useBulkUnit: Boolean,
        paymentMethod: PaymentMethod,
        creditCustomerId: String?
    ) -> Unit,
    onRecordRepayment: (customerId: String, amountNaira: Double) -> Unit,
    onQuickReceiveStock: (
        sku: SkuEntity,
        quantityAdded: Int,
        unitCostNaira: Double,
        supplierName: String,
        applyRecommendedSellPrice: Boolean
    ) -> Unit,
    onOpenAddItem: () -> Unit,
    onNavigateToIntake: () -> Unit,
    buildWhatsAppReminder: (CreditCustomerEntity) -> String,
    onOpenVoice: () -> Unit,
    onCopiedToast: (String) -> Unit
) {
    val context = LocalContext.current
    val canSell = role == UserRole.OWNER || role == UserRole.ATTENDANT || permissions.allowCounterSales
    val canViewCredit = role == UserRole.OWNER || (role == UserRole.MANAGER && permissions.viewCreditLedger)
    val canReceiveStock = role == UserRole.OWNER || (role == UserRole.MANAGER && permissions.allowIntakeOcr)
    val canShareWhatsapp = role == UserRole.OWNER || role == UserRole.ATTENDANT ||
        (role == UserRole.MANAGER && permissions.allowWhatsappShare)
    val canUseVoice = role == UserRole.OWNER || role == UserRole.ATTENDANT || permissions.allowVoiceAssistant
    val canSeeCostValues = role == UserRole.OWNER || (role == UserRole.MANAGER && permissions.viewFinancialValues)

    // 0 = Inventory, 1 = Sales & Intake, 2 = Credit Book
    var activeSegment by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf(LedgerStatusFilter.ALL) }
    var showCheckoutSheet by remember { mutableStateOf(false) }

    var selectedSku by remember(skus) { mutableStateOf(skus.firstOrNull()) }
    var useBulkUnit by remember { mutableStateOf(false) }
    var quantity by remember { mutableIntStateOf(1) }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var selectedCustomer by remember(customers) { mutableStateOf(customers.firstOrNull()) }

    var repaymentDialogCustomer by remember { mutableStateOf<CreditCustomerEntity?>(null) }
    var repaymentAmountText by remember { mutableStateOf("") }

    var showReceiveStockDialog by remember { mutableStateOf(false) }
    var receiveQtyText by remember { mutableStateOf("20") }
    var receiveUnitCostText by remember { mutableStateOf("") }
    var receiveSupplierText by remember { mutableStateOf("") }
    var applyRecSellPrice by remember { mutableStateOf(true) }

    LaunchedEffect(initialQuickAction, canSell, canReceiveStock, canViewCredit) {
        when (initialQuickAction) {
            "sale" -> if (canSell) {
                paymentMethod = PaymentMethod.CASH
                quantity = 1
                showCheckoutSheet = true
            }
            "damage" -> if (canSell) {
                paymentMethod = PaymentMethod.DAMAGE_WRITEOFF
                quantity = 1
                showCheckoutSheet = true
            }
            "receive" -> if (canReceiveStock) {
                receiveUnitCostText = selectedSku?.costPriceNaira?.toInt()?.toString().orEmpty()
                showReceiveStockDialog = true
            }
            "credit" -> if (canViewCredit) {
                activeSegment = 2
            }
        }
        if (initialQuickAction != null) {
            onConsumeQuickAction()
        }
    }

    LaunchedEffect(canViewCredit) {
        if (!canViewCredit) {
            if (activeSegment == 2) activeSegment = 0
            if (paymentMethod == PaymentMethod.ON_CREDIT) paymentMethod = PaymentMethod.CASH
        }
    }

    LaunchedEffect(skus) {
        if (selectedSku == null || skus.none { it.id == selectedSku?.id }) {
            selectedSku = skus.firstOrNull()
        }
    }

    LaunchedEffect(customers) {
        if (selectedCustomer == null || customers.none { it.id == selectedCustomer?.id }) {
            selectedCustomer = customers.firstOrNull()
        }
    }

    if (repaymentDialogCustomer != null) {
        val cust = repaymentDialogCustomer!!
        AlertDialog(
            onDismissRequest = { repaymentDialogCustomer = null },
            containerColor = PureWhite,
            title = { Text("Record Part-Payment", color = InkPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${cust.customerName} owes ${NairaFormatter.format(cust.outstandingBalanceNaira)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary
                    )
                    OutlinedTextField(
                        value = repaymentAmountText,
                        onValueChange = {
                            repaymentAmountText = it.filter { c -> c.isDigit() || c == '.' }.take(10)
                        },
                        label = { Text("Amount Paid (₦)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = repaymentAmountText.toDoubleOrNull() ?: 0.0
                        if (amt > 0.0) {
                            onRecordRepayment(cust.id, amt)
                            repaymentDialogCustomer = null
                            repaymentAmountText = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary, contentColor = PureWhite),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Save Payment")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { repaymentDialogCustomer = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showReceiveStockDialog && selectedSku != null) {
        val targetSku = selectedSku!!
        val parsedCost = receiveUnitCostText.toDoubleOrNull() ?: targetSku.costPriceNaira
        val costRosePct = if (targetSku.costPriceNaira > 0.0) {
            ((parsedCost - targetSku.costPriceNaira) / targetSku.costPriceNaira) * 100.0
        } else 0.0
        val recommendedSell = kotlin.math.ceil(
            (parsedCost / (1.0 - targetSku.marginPercentFloor / 100.0)) / 50.0
        ) * 50.0

        AlertDialog(
            onDismissRequest = { showReceiveStockDialog = false },
            containerColor = PureWhite,
            title = {
                Text(
                    text = "Receive Stock",
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${targetSku.name} (Book: ${targetSku.currentBookStock} ${targetSku.retailUnitName}s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        skus.forEach { s ->
                            FilterChip(
                                selected = s.id == targetSku.id,
                                onClick = {
                                    selectedSku = s
                                    receiveUnitCostText = s.costPriceNaira.toInt().toString()
                                },
                                label = { Text(s.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = receiveQtyText,
                        onValueChange = { receiveQtyText = it.filter(Char::isDigit).take(6) },
                        label = { Text("Quantity Received (${targetSku.retailUnitName}s)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (canSeeCostValues) {
                        OutlinedTextField(
                            value = receiveUnitCostText,
                            onValueChange = {
                                receiveUnitCostText = it.filter { c -> c.isDigit() || c == '.' }.take(10)
                            },
                            label = { Text("Unit Cost (₦)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (costRosePct > 3.0) {
                            Surface(
                                color = WarningContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "Replacement cost rose +${String.format("%.1f", costRosePct)}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = OnWarningContainer
                                    )
                                    Text(
                                        text = "Suggested sell price: ${NairaFormatter.format(recommendedSell)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OnWarningContainer
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(
                                            checked = applyRecSellPrice,
                                            onCheckedChange = { applyRecSellPrice = it }
                                        )
                                        Text(
                                            text = "Update shelf sell price",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = OnWarningContainer
                                        )
                                    }
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = receiveSupplierText,
                        onValueChange = { receiveSupplierText = it.take(160) },
                        label = { Text("Supplier Name (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextButton(
                        onClick = {
                            showReceiveStockDialog = false
                            onNavigateToIntake()
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Scan Full Waybill (OCR) Instead", color = CobaltPrimary)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val qty = receiveQtyText.toIntOrNull() ?: 0
                        if (qty > 0) {
                            onQuickReceiveStock(
                                targetSku,
                                qty,
                                parsedCost,
                                receiveSupplierText,
                                applyRecSellPrice && costRosePct > 3.0
                            )
                            showReceiveStockDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary, contentColor = PureWhite),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("confirm_quick_receive_button")
                ) {
                    Text("Add to Stock")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showReceiveStockDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // Checkout / Damage Modal Bottom Sheet
    if (showCheckoutSheet && canSell) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCheckoutSheet = false },
            sheetState = sheetState,
            containerColor = PureWhite
        ) {
            CheckoutSheetContent(
                skus = skus,
                customers = customers,
                selectedSku = selectedSku,
                onSelectSku = { selectedSku = it },
                useBulkUnit = useBulkUnit,
                onUseBulkChange = { useBulkUnit = it },
                quantity = quantity,
                onQuantityChange = { quantity = it },
                paymentMethod = paymentMethod,
                onPaymentMethodChange = { paymentMethod = it },
                selectedCustomer = selectedCustomer,
                onSelectCustomer = { selectedCustomer = it },
                canViewCredit = canViewCredit,
                canUseVoice = canUseVoice,
                canSeeCostValues = canSeeCostValues,
                onOpenVoice = {
                    showCheckoutSheet = false
                    onOpenVoice()
                },
                onSubmit = {
                    val sku = selectedSku ?: return@CheckoutSheetContent
                    onSubmitSale(
                        sku.id,
                        quantity,
                        useBulkUnit,
                        paymentMethod,
                        selectedCustomer?.id
                    )
                    quantity = 1
                    showCheckoutSheet = false
                }
            )
        }
    }

    val segmentLabels = if (canViewCredit) {
        listOf("Inventory", "Sales & Intake", "Credit Book")
    } else {
        listOf("Inventory", "Sales & Intake")
    }
    val segmentTags = if (canViewCredit) {
        listOf("ledger_tab_inventory", "ledger_tab_sales", "counter_tab_credit_ledger")
    } else {
        listOf("ledger_tab_inventory", "ledger_tab_sales")
    }

    val normalizedQuery = searchQuery.trim().lowercase()
    val filteredSkus = remember(skus, normalizedQuery, statusFilter, ledgerEntries) {
        val unsyncedSkuIds = if (statusFilter == LedgerStatusFilter.PENDING_SYNC) {
            ledgerEntries.filter { !it.synced }.map { it.skuId }.toSet()
        } else emptySet()
        skus.filter { sku ->
            val matchesSearch = normalizedQuery.isEmpty() ||
                sku.name.lowercase().contains(normalizedQuery) ||
                sku.category.lowercase().contains(normalizedQuery) ||
                sku.retailUnitName.lowercase().contains(normalizedQuery) ||
                sku.bulkUnitName.lowercase().contains(normalizedQuery)
            val matchesStatus = when (statusFilter) {
                LedgerStatusFilter.ALL -> true
                LedgerStatusFilter.VARIANCE -> sku.lastVerifiedCount != sku.currentBookStock
                LedgerStatusFilter.CREDIT_DUE -> true
                LedgerStatusFilter.PENDING_SYNC -> sku.id in unsyncedSkuIds
            }
            matchesSearch && matchesStatus
        }
    }
    val filteredCustomers = remember(customers, normalizedQuery, statusFilter) {
        customers.filter { cust ->
            val matchesSearch = normalizedQuery.isEmpty() ||
                cust.customerName.lowercase().contains(normalizedQuery) ||
                cust.businessOrSiteName.lowercase().contains(normalizedQuery) ||
                cust.phoneNumber.lowercase().contains(normalizedQuery)
            val matchesStatus = when (statusFilter) {
                LedgerStatusFilter.CREDIT_DUE -> cust.outstandingBalanceNaira > 0.0
                else -> true
            }
            matchesSearch && matchesStatus
        }
    }
    val totalOutstandingCredit = remember(customers) {
        customers.sumOf { it.outstandingBalanceNaira.coerceAtLeast(0.0) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Segmented Control (Inventory | Sales & Intake | Credit Book)
        item {
            AppleSegmentedControl(
                items = segmentLabels,
                selectedIndex = activeSegment.coerceIn(0, segmentLabels.lastIndex),
                onSelect = { activeSegment = it },
                testTags = segmentTags
            )
        }

        // iOS Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it.take(80) },
                placeholder = {
                    Text(
                        text = "Search cement, rods, or buyers...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Search ledger",
                        tint = InkSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear search",
                                tint = InkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = PureWhite,
                    unfocusedContainerColor = PureWhite,
                    focusedBorderColor = CobaltPrimary,
                    unfocusedBorderColor = HairlineOutline,
                    focusedTextColor = InkPrimary,
                    unfocusedTextColor = InkPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("ledger_search_input")
            )
        }

        // Fast Status Filter Chips (All | Variance | Credit Due | Pending Sync)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LedgerStatusFilter.entries
                    .filter { it != LedgerStatusFilter.CREDIT_DUE || canViewCredit }
                    .forEach { filter ->
                        val selected = statusFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = {
                                statusFilter = filter
                                when (filter) {
                                    LedgerStatusFilter.CREDIT_DUE -> if (canViewCredit) activeSegment = 2
                                    LedgerStatusFilter.PENDING_SYNC -> if (activeSegment == 2) activeSegment = 1
                                    else -> Unit
                                }
                            },
                            label = {
                                Text(
                                    text = filter.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CobaltContainer,
                                selectedLabelColor = OnCobaltContainer,
                                containerColor = PureWhite,
                                labelColor = InkPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = HairlineOutline,
                                selectedBorderColor = CobaltPrimary
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("ledger_filter_${filter.name.lowercase()}")
                        )
                    }
            }
        }

        // Single-Row Quick Actions Grid (+ Sale, + Intake, + Damage)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (canSell) {
                    QuickActionTile(
                        label = "+ Sale",
                        primary = true,
                        onClick = {
                            paymentMethod = PaymentMethod.CASH
                            quantity = 1
                            showCheckoutSheet = true
                        },
                        testTag = "quick_action_record_sale",
                        modifier = Modifier.weight(1f)
                    )
                }

                if (canReceiveStock) {
                    QuickActionTile(
                        label = "+ Intake",
                        primary = false,
                        onClick = {
                            if (selectedSku != null) {
                                receiveUnitCostText = selectedSku?.costPriceNaira?.toInt()?.toString().orEmpty()
                                showReceiveStockDialog = true
                            } else {
                                onNavigateToIntake()
                            }
                        },
                        testTag = "quick_action_receive_stock",
                        modifier = Modifier.weight(1f)
                    )
                }

                if (canSell) {
                    QuickActionTile(
                        label = "+ Damage",
                        primary = false,
                        onClick = {
                            paymentMethod = PaymentMethod.DAMAGE_WRITEOFF
                            quantity = 1
                            showCheckoutSheet = true
                        },
                        testTag = "quick_action_log_damage",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // WhatsApp Receipt Banner after completing a sale
        if (!lastSaleReceipt.isNullOrBlank()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = EmeraldContainer),
                    border = BorderStroke(1.dp, EmeraldVerified.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("whatsapp_sale_receipt_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sale Recorded",
                                style = MaterialTheme.typography.titleMedium,
                                color = OnEmeraldContainer
                            )
                            Text(
                                text = "Share receipt directly to buyer on WhatsApp",
                                style = MaterialTheme.typography.bodySmall,
                                color = OnEmeraldContainer
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Button(
                                onClick = {
                                    ShareHelper.shareToWhatsAppOrChooser(context, lastSaleReceipt)
                                    onCopiedToast("WhatsApp receipt drafted.")
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CobaltPrimary,
                                    contentColor = PureWhite
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .testTag("send_whatsapp_receipt_button")
                            ) {
                                Icon(Icons.Filled.Receipt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Receipt", style = MaterialTheme.typography.labelMedium)
                            }
                            IconButton(
                                onClick = onDismissReceipt,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Dismiss receipt banner",
                                    tint = OnEmeraldContainer
                                )
                            }
                        }
                    }
                }
            }
        }

        // Panel Content
        when (activeSegment) {
            0 -> {
                // Panel 1: Inventory View (Grouped White Card matching Apple HIG prototype)
                if (role == UserRole.OWNER) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Store Catalog (${filteredSkus.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = InkSecondary
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onOpenAddItem() }
                                    .padding(horizontal = 8.dp)
                                    .testTag("quick_action_add_item")
                            ) {
                                Text(
                                    text = "+ Add Item",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CobaltPrimary
                                )
                            }
                        }
                    }
                }
                item {
                    Surface(
                        color = PureWhite,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, HairlineOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (filteredSkus.isEmpty()) {
                            Text(
                                text = if (normalizedQuery.isNotEmpty()) {
                                    "No items match \"$searchQuery\"."
                                } else {
                                    "No inventory items in this store template yet."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                                modifier = Modifier.padding(20.dp)
                            )
                        } else {
                            Column {
                                filteredSkus.forEachIndexed { idx, sku ->
                                    if (idx > 0) HorizontalDivider(color = HairlineOutline)
                                    val isLow = sku.currentBookStock <= sku.reorderPoint
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = canSell) {
                                                selectedSku = sku
                                                paymentMethod = PaymentMethod.CASH
                                                quantity = 1
                                                showCheckoutSheet = true
                                            }
                                            .padding(20.dp)
                                            .testTag("counter_sku_card_${sku.id}"),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 12.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = sku.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = InkPrimary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "1 ${sku.bulkUnitName} = ${sku.unitsPerBulk} ${sku.retailUnitName}s",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = InkSecondary
                                            )
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    text = "${sku.currentBookStock} ${sku.retailUnitName}s",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = if (isLow) OnWarningContainer else InkPrimary
                                                )
                                                Text(
                                                    text = NairaFormatter.format(sku.sellingPriceNaira),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = InkSecondary
                                                )
                                            }
                                            if (canShareWhatsapp) {
                                                IconButton(
                                                    onClick = { onShareSku(sku) },
                                                    modifier = Modifier.size(48.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Share,
                                                        contentDescription = "Share ${sku.name}",
                                                        tint = InkSecondary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                // Panel 2: Sales & Intake Chronological Feed
                item {
                    val sortedEntries = remember(ledgerEntries, normalizedQuery, statusFilter) {
                        ledgerEntries
                            .sortedByDescending { it.timestampMs }
                            .filter { entry ->
                                val matchesQuery = normalizedQuery.isEmpty() ||
                                    entry.skuName.lowercase().contains(normalizedQuery) ||
                                    entry.note.lowercase().contains(normalizedQuery) ||
                                    entry.staffName.lowercase().contains(normalizedQuery) ||
                                    entry.eventType.lowercase().contains(normalizedQuery)
                                val matchesStatus = when (statusFilter) {
                                    LedgerStatusFilter.ALL -> true
                                    LedgerStatusFilter.VARIANCE ->
                                        entry.eventType == LedgerEventType.AUDIT.name &&
                                            !entry.note.contains("(Var: +0)")
                                    LedgerStatusFilter.CREDIT_DUE ->
                                        entry.note.startsWith("On-Credit", ignoreCase = true)
                                    LedgerStatusFilter.PENDING_SYNC -> !entry.synced
                                }
                                matchesQuery && matchesStatus
                            }
                    }
                    Surface(
                        color = PureWhite,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, HairlineOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (sortedEntries.isEmpty()) {
                            Text(
                                text = if (normalizedQuery.isNotEmpty()) {
                                    "No ledger entries match \"$searchQuery\"."
                                } else {
                                    "No sales, waybill intakes, or write-offs logged yet."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                                modifier = Modifier.padding(20.dp)
                            )
                        } else {
                            Column {
                                sortedEntries.forEachIndexed { idx, entry ->
                                    if (idx > 0) HorizontalDivider(color = HairlineOutline)
                                    val isCredit = entry.eventType == LedgerEventType.SALE.name &&
                                        entry.note.startsWith("On-Credit", ignoreCase = true)
                                    val kindPrefix = when (entry.eventType) {
                                        LedgerEventType.SALE.name -> if (isCredit) "Credit" else "Sale"
                                        LedgerEventType.INTAKE.name -> "Intake"
                                        LedgerEventType.DAMAGE_WRITEOFF.name -> "Damage"
                                        LedgerEventType.AUDIT.name -> "Audit"
                                        else -> "Opening"
                                    }
                                    val absUnits = abs(entry.deltaUnits)
                                    val rightLabel = when (entry.eventType) {
                                        LedgerEventType.SALE.name -> {
                                            val total = absUnits * entry.unitValueNaira
                                            if (isCredit) NairaFormatter.format(total) else "+${NairaFormatter.format(total)}"
                                        }
                                        LedgerEventType.INTAKE.name -> "+${entry.deltaUnits} Units"
                                        LedgerEventType.DAMAGE_WRITEOFF.name -> "-$absUnits Units"
                                        else -> if (entry.deltaUnits >= 0) "+${entry.deltaUnits} Units" else "${entry.deltaUnits} Units"
                                    }
                                    val rightColor = when {
                                        isCredit -> OnWarningContainer
                                        entry.eventType == LedgerEventType.INTAKE.name -> OnEmeraldContainer
                                        entry.eventType == LedgerEventType.DAMAGE_WRITEOFF.name -> CrimsonAlert
                                        else -> InkPrimary
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(20.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 12.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = "$kindPrefix · $absUnits ${entry.skuName}",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = InkPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${entry.note} · ${NairaFormatter.formatRelativeTime(entry.timestampMs)} · ${entry.staffName}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = InkSecondary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = rightLabel,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = rightColor,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                // Panel 3: Credit Book View
                item {
                    Surface(
                        color = PureWhite,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, HairlineOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("total_outstanding_credit_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Total Outstanding Credit",
                                style = MaterialTheme.typography.labelMedium,
                                color = InkSecondary
                            )
                            Text(
                                text = NairaFormatter.format(totalOutstandingCredit),
                                style = MaterialTheme.typography.titleLarge,
                                color = InkPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                if (filteredCustomers.isEmpty()) {
                    item {
                        Surface(
                            color = PureWhite,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, HairlineOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (normalizedQuery.isNotEmpty()) {
                                    "No credit accounts match \"$searchQuery\"."
                                } else {
                                    "No contractor trade credit accounts recorded yet."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    }
                } else {
                    items(filteredCustomers, key = { it.id }) { cust ->
                        val agingDays = NairaFormatter.daysBetween(cust.oldestInvoiceTimestampMs)
                        val isOverdue = cust.outstandingBalanceNaira > 0 && agingDays >= 5

                        Surface(
                            color = PureWhite,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, HairlineOutline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("credit_customer_card_${cust.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = cust.customerName,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = InkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${cust.businessOrSiteName} · ${cust.phoneNumber}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        when {
                                            cust.outstandingBalanceNaira <= 0.0 -> {
                                                Surface(
                                                    color = EmeraldContainer,
                                                    shape = CircleShape
                                                ) {
                                                    Text(
                                                        text = "Settled",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = OnEmeraldContainer,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                            isOverdue -> {
                                                Surface(
                                                    color = WarningContainer,
                                                    shape = CircleShape
                                                ) {
                                                    Text(
                                                        text = "$agingDays days overdue",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = OnWarningContainer,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                            else -> {
                                                Text(
                                                    text = "Invoice $agingDays day(s) · Limit ${NairaFormatter.formatCompact(cust.creditLimitNaira)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = InkSecondary
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = NairaFormatter.format(cust.outstandingBalanceNaira),
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = if (cust.outstandingBalanceNaira > 0) InkPrimary else EmeraldVerified,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            repaymentDialogCustomer = cust
                                            repaymentAmountText = ""
                                        },
                                        enabled = cust.outstandingBalanceNaira > 0.0,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, HairlineOutline),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = PureWhite,
                                            contentColor = InkPrimary
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("record_payment_${cust.id}")
                                    ) {
                                        Text(
                                            text = "Part-Pay",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }

                                    if (canShareWhatsapp) {
                                        Button(
                                            onClick = {
                                                val msg = buildWhatsAppReminder(cust)
                                                ShareHelper.shareToWhatsAppOrChooser(context, msg, cust.phoneNumber)
                                                onCopiedToast("WhatsApp reminder drafted for ${cust.customerName}.")
                                            },
                                            enabled = cust.outstandingBalanceNaira > 0.0,
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = CobaltContainer,
                                                contentColor = OnCobaltContainer
                                            ),
                                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                            modifier = Modifier
                                                .weight(1.35f)
                                                .heightIn(min = 48.dp)
                                                .testTag("whatsapp_reminder_${cust.id}")
                                        ) {
                                            Text(
                                                text = "WhatsApp Reminder",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    primary: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = if (primary) CobaltPrimary else PureWhite,
        shape = RoundedCornerShape(12.dp),
        border = if (primary) null else BorderStroke(1.dp, HairlineOutline),
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (primary) PureWhite else InkPrimary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CheckoutSheetContent(
    skus: List<SkuEntity>,
    customers: List<CreditCustomerEntity>,
    selectedSku: SkuEntity?,
    onSelectSku: (SkuEntity) -> Unit,
    useBulkUnit: Boolean,
    onUseBulkChange: (Boolean) -> Unit,
    quantity: Int,
    onQuantityChange: (Int) -> Unit,
    paymentMethod: PaymentMethod,
    onPaymentMethodChange: (PaymentMethod) -> Unit,
    selectedCustomer: CreditCustomerEntity?,
    onSelectCustomer: (CreditCustomerEntity) -> Unit,
    canViewCredit: Boolean,
    canUseVoice: Boolean,
    canSeeCostValues: Boolean,
    onOpenVoice: () -> Unit,
    onSubmit: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (paymentMethod == PaymentMethod.DAMAGE_WRITEOFF) {
                    "Log Damaged Goods"
                } else {
                    "10-Second Counter Sale"
                },
                style = MaterialTheme.typography.titleLarge,
                color = InkPrimary
            )
            if (canUseVoice) {
                Surface(
                    onClick = onOpenVoice,
                    color = CobaltContainer,
                    shape = CircleShape,
                    modifier = Modifier.testTag("speak_sale_voice_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = "Speak Sale",
                            tint = CobaltPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Voice",
                            style = MaterialTheme.typography.labelMedium,
                            color = OnCobaltContainer
                        )
                    }
                }
            }
        }

        // SKU Picker
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            skus.forEach { sku ->
                val isSelected = selectedSku?.id == sku.id
                Surface(
                    onClick = { onSelectSku(sku) },
                    color = if (isSelected) CobaltContainer else SurfaceLow,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) CobaltPrimary else HairlineOutline
                    ),
                    modifier = Modifier.width(172.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = sku.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${NairaFormatter.format(sku.sellingPriceNaira)} / ${sku.retailUnitName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = CobaltPrimary
                        )
                        Text(
                            text = "${sku.currentBookStock} ${sku.retailUnitName}s on book",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }
            }
        }

        selectedSku?.let { sku ->
            val retailUnitsDeducted = if (useBulkUnit) quantity * sku.unitsPerBulk else quantity
            val totalAmount = retailUnitsDeducted * sku.sellingPriceNaira
            val exceedsStock = retailUnitsDeducted > sku.currentBookStock
            val creditExceeded = paymentMethod == PaymentMethod.ON_CREDIT &&
                selectedCustomer != null &&
                selectedCustomer.creditLimitNaira > 0.0 &&
                selectedCustomer.outstandingBalanceNaira + totalAmount > selectedCustomer.creditLimitNaira
            val canSubmitEntry = sku.currentBookStock > 0 &&
                !exceedsStock &&
                !creditExceeded &&
                (paymentMethod != PaymentMethod.ON_CREDIT || selectedCustomer != null)

            // Unit & Quantity
            Surface(
                color = SurfaceLow,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, HairlineOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Filled.SwapHoriz,
                                contentDescription = null,
                                tint = CobaltPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "1 ${sku.bulkUnitName} = ${sku.unitsPerBulk} ${sku.retailUnitName}s",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = !useBulkUnit,
                                onClick = { onUseBulkChange(false) },
                                label = { Text(sku.retailUnitName) },
                                modifier = Modifier.testTag("unit_toggle_retail")
                            )
                            FilterChip(
                                selected = useBulkUnit,
                                onClick = { onUseBulkChange(true) },
                                label = { Text(sku.bulkUnitName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CobaltContainer,
                                    selectedLabelColor = OnCobaltContainer
                                ),
                                modifier = Modifier.testTag("unit_toggle_bulk")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Deducts $retailUnitsDeducted ${sku.retailUnitName}(s)",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (exceedsStock) CrimsonAlert else InkSecondary
                            )
                            Text(
                                text = if (paymentMethod == PaymentMethod.DAMAGE_WRITEOFF) {
                                    if (canSeeCostValues) {
                                        "Write-off: ${NairaFormatter.format(retailUnitsDeducted * sku.costPriceNaira)}"
                                    } else {
                                        "$retailUnitsDeducted ${sku.retailUnitName}(s) damaged"
                                    }
                                } else {
                                    NairaFormatter.format(totalAmount)
                                },
                                style = MaterialTheme.typography.headlineMedium,
                                color = InkPrimary
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                onClick = { onQuantityChange((quantity - 1).coerceAtLeast(1)) },
                                color = PureWhite,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, HairlineOutline),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("counter_qty_minus")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Remove, contentDescription = "Decrease quantity", tint = InkPrimary)
                                }
                            }
                            Text(
                                text = "$quantity",
                                style = MaterialTheme.typography.headlineMedium,
                                color = InkPrimary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(36.dp)
                            )
                            Surface(
                                onClick = { onQuantityChange(quantity + 1) },
                                color = PureWhite,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, HairlineOutline),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("counter_qty_plus")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Add, contentDescription = "Increase quantity", tint = InkPrimary)
                                }
                            }
                        }
                    }
                }
            }

            // Payment Method Grid
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PaymentChoiceTile(
                        label = PaymentMethod.CASH.label,
                        selected = paymentMethod == PaymentMethod.CASH,
                        onClick = { onPaymentMethodChange(PaymentMethod.CASH) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("payment_cash")
                    )
                    PaymentChoiceTile(
                        label = PaymentMethod.TRANSFER_POS.label,
                        selected = paymentMethod == PaymentMethod.TRANSFER_POS,
                        onClick = { onPaymentMethodChange(PaymentMethod.TRANSFER_POS) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("payment_pos")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (canViewCredit) {
                        PaymentChoiceTile(
                            label = PaymentMethod.ON_CREDIT.label,
                            selected = paymentMethod == PaymentMethod.ON_CREDIT,
                            onClick = { onPaymentMethodChange(PaymentMethod.ON_CREDIT) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("payment_credit")
                        )
                    }
                    PaymentChoiceTile(
                        label = PaymentMethod.DAMAGE_WRITEOFF.label,
                        selected = paymentMethod == PaymentMethod.DAMAGE_WRITEOFF,
                        isDanger = true,
                        onClick = { onPaymentMethodChange(PaymentMethod.DAMAGE_WRITEOFF) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("payment_damage")
                    )
                }
            }

            if (paymentMethod == PaymentMethod.ON_CREDIT) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Contractor / Trade Account",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkPrimary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        customers.forEach { cust ->
                            FilterChip(
                                selected = selectedCustomer?.id == cust.id,
                                onClick = { onSelectCustomer(cust) },
                                label = {
                                    Text("${cust.customerName} (${NairaFormatter.formatCompact(cust.outstandingBalanceNaira)})")
                                }
                            )
                        }
                    }
                }
            }

            if (exceedsStock) {
                Text(
                    text = "Insufficient stock: only ${sku.currentBookStock} ${sku.retailUnitName}(s) available.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CrimsonAlert
                )
            } else if (creditExceeded) {
                Text(
                    text = "Credit limit exceeded for ${selectedCustomer.customerName} (Limit: ${NairaFormatter.format(selectedCustomer.creditLimitNaira)}).",
                    style = MaterialTheme.typography.bodySmall,
                    color = CrimsonAlert
                )
            } else if (paymentMethod == PaymentMethod.ON_CREDIT && selectedCustomer == null) {
                Text(
                    text = "Select a contractor or trade customer to charge on credit.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CrimsonAlert
                )
            }

            Button(
                onClick = onSubmit,
                enabled = canSubmitEntry,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (paymentMethod == PaymentMethod.DAMAGE_WRITEOFF) CrimsonAlert else CobaltPrimary,
                    contentColor = PureWhite
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("complete_counter_entry_button")
            ) {
                Icon(Icons.Filled.PointOfSale, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (paymentMethod == PaymentMethod.DAMAGE_WRITEOFF) {
                        "Log Damage Write-off ($retailUnitsDeducted ${sku.retailUnitName}s)"
                    } else {
                        "Complete ${paymentMethod.label} · ${NairaFormatter.format(totalAmount)}"
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun PaymentChoiceTile(
    label: String,
    selected: Boolean,
    isDanger: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = if (isDanger) CrimsonAlert else CobaltPrimary
    Surface(
        onClick = onClick,
        color = if (selected) activeColor else PureWhite,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (selected) activeColor else HairlineOutline),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) PureWhite else InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
