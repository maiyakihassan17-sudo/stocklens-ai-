package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AuditLogEntity
import com.example.data.local.SkuEntity
import com.example.data.local.StockLedgerEntity
import com.example.data.model.AuditChainStatus
import com.example.data.model.LedgerEventType
import com.example.data.model.ManagerPermissions
import com.example.data.model.UserRole
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.StockImageThumbnail
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.OnCobaltContainer
import com.example.ui.theme.OnCrimsonContainer
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.OnWarningContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceLow
import com.example.ui.theme.WarningContainer
import com.example.ui.theme.WarningGold
import com.example.ui.viewmodel.DashboardMetrics
import com.example.ui.viewmodel.SyncStatusState
import com.example.util.NairaFormatter
import com.example.util.ShareHelper
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

@Composable
fun DashboardScreen(
    role: UserRole,
    permissions: ManagerPermissions,
    metrics: DashboardMetrics,
    skus: List<SkuEntity>,
    auditLogs: List<AuditLogEntity>,
    ledgerEntries: List<StockLedgerEntity>,
    buildShiftHandoverSummary: (
        cashSalesNaira: Double,
        transferSalesNaira: Double,
        creditSalesNaira: Double,
        endOfDayPhotoVerified: Boolean
    ) -> String,
    onNavigateToScan: () -> Unit,
    onNavigateToCounter: (initialAction: String?) -> Unit,
    onNavigateToIntake: () -> Unit = {},
    onOpenStorefront: () -> Unit,
    onOpenVoice: () -> Unit,
    onCopiedToast: (String) -> Unit,
    syncStatus: SyncStatusState = SyncStatusState()
) {
    val context = LocalContext.current
    var showAllAudits by remember { mutableStateOf(false) }
    var endOfDayPhotoVerified by remember { mutableStateOf(false) }

    if (role == UserRole.ATTENDANT) {
        AttendantHomeDashboard(
            skus = skus,
            auditLogs = auditLogs,
            ledgerEntries = ledgerEntries,
            onNavigateToScan = onNavigateToScan,
            onNavigateToCounter = onNavigateToCounter,
            onNavigateToIntake = onNavigateToIntake,
            onOpenVoice = onOpenVoice
        )
        return
    }

    val canSeeFinancials = role == UserRole.OWNER || permissions.viewFinancialValues
    val canSeeAuditHistory = role == UserRole.OWNER || permissions.viewAuditHistory
    val canShareWhatsapp = role == UserRole.OWNER || permissions.allowWhatsappShare

    val todayStartMs = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val todaySales = ledgerEntries.filter {
        it.eventType == LedgerEventType.SALE.name && it.timestampMs >= todayStartMs
    }
    val cashTotal = todaySales
        .filter { it.note.startsWith("Cash", ignoreCase = true) }
        .sumOf { abs(it.deltaUnits) * it.unitValueNaira }
    val transferTotal = todaySales
        .filter { it.note.startsWith("Transfer", ignoreCase = true) }
        .sumOf { abs(it.deltaUnits) * it.unitValueNaira }
    val creditTotal = todaySales
        .filter { it.note.startsWith("On-Credit", ignoreCase = true) }
        .sumOf { abs(it.deltaUnits) * it.unitValueNaira }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 3 Calm KPI Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                KpiMetricCard(
                    title = if (canSeeFinancials) "Total Stock Value" else "Active Store SKUs",
                    value = if (canSeeFinancials) {
                        NairaFormatter.format(metrics.totalStockValueNaira)
                    } else {
                        "${skus.size} Tracked Items"
                    },
                    subtitle = "${skus.size} items · ${skus.sumOf { it.currentBookStock }} total units on book",
                    isHero = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiMetricCard(
                        title = "Today's Sales & Credit",
                        value = if (canSeeFinancials) {
                            NairaFormatter.format(metrics.todayTotalSalesNaira)
                        } else {
                            "${todaySales.size} sales"
                        },
                        subtitle = if (canSeeFinancials) {
                            "${NairaFormatter.formatCompact(cashTotal + transferTotal)} Cash/Transfer"
                        } else {
                            "${ledgerEntries.size} movements"
                        },
                        secondarySubtitle = if (canSeeFinancials) {
                            "${NairaFormatter.formatCompact(creditTotal)} Credit"
                        } else {
                            null
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )

                    val hasVariances = metrics.activeVarianceCount > 0
                    KpiMetricCard(
                        title = "Stock Variances",
                        value = if (hasVariances) "${metrics.activeVarianceCount} Flagged" else "0 Flagged",
                        valueColor = if (hasVariances) CrimsonAlert else EmeraldVerified,
                        subtitle = when {
                            !hasVariances -> "All counts match"
                            canSeeFinancials -> "-${NairaFormatter.format(metrics.varianceValueAtRiskNaira)} at risk"
                            else -> "Needs physical recount"
                        },
                        subtitleColor = if (hasVariances) CrimsonAlert else InkSecondary,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }

                // YC-grade Operational Health & Exception Strip (Owner / Manager)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExceptionMiniCard(
                        label = "Variance Rate",
                        value = "${String.format(Locale.US, "%.1f", metrics.varianceRatePercent)}%",
                        detail = "${metrics.activeVarianceCount}/${skus.size} SKUs",
                        isAlert = metrics.varianceRatePercent >= 15.0,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    ExceptionMiniCard(
                        label = "Overdue Credit",
                        value = if (canSeeFinancials) {
                            NairaFormatter.formatCompact(metrics.overdueCreditNaira)
                        } else {
                            "${metrics.overdueCreditCount} Accts"
                        },
                        detail = if (metrics.overdueCreditCount > 0) {
                            "${metrics.overdueCreditCount} > 14d"
                        } else {
                            "Current"
                        },
                        isAlert = metrics.overdueCreditCount > 0,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val syncLagText = when {
                        !syncStatus.effectiveOnline -> "Offline"
                        syncStatus.pendingCount > 0 -> "${syncStatus.pendingCount} Queued"
                        syncStatus.lastSyncedAtMs != null -> NairaFormatter.formatRelativeTime(syncStatus.lastSyncedAtMs)
                        else -> "Synced"
                    }
                    ExceptionMiniCard(
                        label = "Sync Lag",
                        value = syncLagText,
                        detail = if (syncStatus.pendingCount > 0) "Tap pill to sync" else "Up to date",
                        isAlert = !syncStatus.effectiveOnline || syncStatus.pendingCount > 0,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    ExceptionMiniCard(
                        label = "Trust Exceptions",
                        value = "${metrics.trustExceptionsCount}",
                        detail = "${metrics.quarantinedCount} held · ${metrics.lowVisibilityAuditsCount} low-vis",
                        isAlert = metrics.trustExceptionsCount > 0,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }

        // Primary Action Card: End-of-Day Shift Handover
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, HairlineOutline),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("shift_handover_card")
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "End-of-Day Shift Handover",
                            style = MaterialTheme.typography.titleLarge,
                            color = InkPrimary
                        )
                        Text(
                            text = "Send today's verified stock counts, cash/transfer totals, and flagged variances directly to WhatsApp.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (endOfDayPhotoVerified) "Closing stack photo verified" else "Include closing stack sign-off",
                            style = MaterialTheme.typography.labelMedium,
                            color = InkSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = endOfDayPhotoVerified,
                            onCheckedChange = { endOfDayPhotoVerified = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PureWhite,
                                checkedTrackColor = EmeraldVerified
                            ),
                            modifier = Modifier.testTag("shift_photo_verified_switch")
                        )
                    }

                    if (canShareWhatsapp) {
                        Button(
                            onClick = {
                                val msg = buildShiftHandoverSummary(
                                    cashTotal,
                                    transferTotal,
                                    creditTotal,
                                    endOfDayPhotoVerified
                                )
                                ShareHelper.shareToWhatsAppOrChooser(context, msg)
                                onCopiedToast("Shift handover summary prepared for WhatsApp.")
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CobaltPrimary,
                                contentColor = PureWhite
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("close_shift_whatsapp_button")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Share Summary to WhatsApp",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                val msg = buildShiftHandoverSummary(
                                    cashTotal,
                                    transferTotal,
                                    creditTotal,
                                    endOfDayPhotoVerified
                                )
                                ShareHelper.copyToClipboard(context, msg)
                                onCopiedToast("Shift summary copied.")
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, HairlineOutline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("close_shift_copy_button")
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Copy Shift Summary", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Low-Stock & Price Alerts (Grouped compact card when triggered)
        if (metrics.lowStockSkus.isNotEmpty() || (canSeeFinancials && metrics.costJumpSkus.isNotEmpty())) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Reorder & Price Alerts",
                            style = MaterialTheme.typography.titleLarge,
                            color = InkPrimary
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onOpenStorefront() }
                                .padding(horizontal = 8.dp)
                                .testTag("overview_reorder_link")
                        ) {
                            Text(
                                text = "Reorder",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = OnCobaltContainer
                            )
                        }
                    }

                    Surface(
                        color = PureWhite,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, HairlineOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            metrics.lowStockSkus.forEachIndexed { idx, sku ->
                                if (idx > 0) HorizontalDivider(color = HairlineOutline)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Warning,
                                            contentDescription = "Low stock alert",
                                            tint = WarningGold,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "${sku.name} (${sku.currentBookStock} ${sku.retailUnitName}s left)",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = InkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(
                                        color = WarningContainer,
                                        shape = CircleShape
                                    ) {
                                        Text(
                                            text = "Low Stock",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = OnWarningContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            if (canSeeFinancials) {
                                val offset = metrics.lowStockSkus.size
                                metrics.costJumpSkus.forEachIndexed { idx, sku ->
                                    if (offset + idx > 0) HorizontalDivider(color = HairlineOutline)
                                    val jumpPct = if (sku.previousCostPriceNaira > 0) {
                                        ((sku.costPriceNaira - sku.previousCostPriceNaira) / sku.previousCostPriceNaira) * 100.0
                                    } else 0.0
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Cost rise: ${sku.name} (+${String.format("%.1f", jumpPct)}%)",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = CrimsonAlert,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = NairaFormatter.format(sku.costPriceNaira),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = CrimsonAlert
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recent Camera Audits (Grouped White Card matching Apple HIG prototype)
        item {
            if (canSeeAuditHistory) {
                val displayedAudits = if (showAllAudits) auditLogs else auditLogs.take(3)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recent Camera Audits",
                            style = MaterialTheme.typography.titleLarge,
                            color = InkPrimary
                        )
                        if (auditLogs.size > 3) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showAllAudits = !showAllAudits }
                                    .padding(horizontal = 8.dp)
                                    .testTag("see_all_audits_button")
                            ) {
                                Text(
                                    text = if (showAllAudits) "Show Less" else "See All",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = OnCobaltContainer
                                )
                            }
                        }
                    }

                    Surface(
                        color = PureWhite,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, HairlineOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (displayedAudits.isEmpty()) {
                            Text(
                                text = "No camera audits logged yet. Tap Scan below to verify your first stack.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                                modifier = Modifier.padding(20.dp)
                            )
                        } else {
                            Column {
                                displayedAudits.forEachIndexed { idx, audit ->
                                    if (idx > 0) {
                                        HorizontalDivider(color = HairlineOutline)
                                    }
                                    AuditGroupRow(audit = audit, showFinancials = canSeeFinancials)
                                }
                            }
                        }
                    }
                }
            } else {
                Surface(
                    color = PureWhite,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, HairlineOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Audit History Restricted",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary
                        )
                        Text(
                            text = "The Store Owner has restricted Manager access to audit logs.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AttendantHomeDashboard(
    skus: List<SkuEntity>,
    auditLogs: List<AuditLogEntity>,
    ledgerEntries: List<StockLedgerEntity>,
    onNavigateToScan: () -> Unit,
    onNavigateToCounter: (initialAction: String?) -> Unit,
    onNavigateToIntake: () -> Unit,
    onOpenVoice: () -> Unit
) {
    val todayStartMs = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    // Build quantity-only shift activity list (no prices, no costs, no margins, no delete buttons)
    val activityRows = remember(auditLogs, ledgerEntries, skus) {
        val auditItems = auditLogs.filter { it.timestampMs >= todayStartMs }.map { a ->
            ShiftActivityUiItem(
                timestampMs = a.timestampMs,
                title = a.skuName,
                subtitle = "Camera Audit · ${NairaFormatter.formatRelativeTime(a.timestampMs)}",
                qtyLabel = "${a.confirmedPhysicalCount} Units",
                isWarning = a.varianceUnits < 0
            )
        }
        val ledgerItems = ledgerEntries.filter { it.timestampMs >= todayStartMs }.map { e ->
            val kind = when (e.eventType) {
                LedgerEventType.SALE.name -> "Sale Logged"
                LedgerEventType.DAMAGE_WRITEOFF.name -> "Damaged Goods"
                LedgerEventType.INTAKE.name -> "Intake Logged"
                else -> e.eventType
            }
            val sign = if (e.deltaUnits > 0) "+${e.deltaUnits}" else "${e.deltaUnits}"
            ShiftActivityUiItem(
                timestampMs = e.timestampMs,
                title = e.skuName,
                subtitle = "$kind · ${NairaFormatter.formatRelativeTime(e.timestampMs)}",
                qtyLabel = if (e.eventType == LedgerEventType.DAMAGE_WRITEOFF.name) {
                    "${abs(e.deltaUnits)} Damaged"
                } else {
                    "$sign Units"
                },
                isWarning = e.eventType == LedgerEventType.DAMAGE_WRITEOFF.name
            )
        }
        val combined = (auditItems + ledgerItems).sortedByDescending { it.timestampMs }.take(6)
        combined.ifEmpty {
            skus.take(4).map { sku ->
                ShiftActivityUiItem(
                    timestampMs = 0L,
                    title = sku.name,
                    subtitle = "Floor Stock Ready · Bay Count",
                    qtyLabel = "${sku.currentBookStock} ${sku.retailUnitName}s",
                    isWarning = sku.currentBookStock <= sku.reorderPoint
                )
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 3 Large Tactile White Action Tiles
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AttendantActionTile(
                    title = "Camera Stock Scan",
                    subtitle = "Verify shelf or stack count",
                    icon = Icons.Filled.CameraAlt,
                    iconBoxColor = CobaltContainer,
                    iconTint = CobaltPrimary,
                    onClick = onNavigateToScan,
                    testTag = "attendant_action_scan_stock"
                )
                AttendantActionTile(
                    title = "Receive Intake (Blind Count)",
                    subtitle = "Log delivery quantities without cost prices",
                    icon = Icons.Filled.DocumentScanner,
                    iconBoxColor = EmeraldContainer,
                    iconTint = OnEmeraldContainer,
                    onClick = onNavigateToIntake,
                    testTag = "attendant_action_receive_intake"
                )
                AttendantActionTile(
                    title = "Record Sale or Credit",
                    subtitle = "10-second counter checkout",
                    icon = Icons.Filled.PointOfSale,
                    iconBoxColor = CobaltContainer,
                    iconTint = CobaltPrimary,
                    onClick = { onNavigateToCounter("sale") },
                    testTag = "attendant_action_record_sale"
                )
                AttendantActionTile(
                    title = "Log Damaged Goods",
                    subtitle = "Photo proof or stack write-off",
                    icon = Icons.Filled.ReportProblem,
                    iconBoxColor = WarningContainer,
                    iconTint = OnWarningContainer,
                    onClick = { onNavigateToCounter("damage") },
                    testTag = "attendant_action_log_damage"
                )

                // Voice Quick Action Strip
                Surface(
                    onClick = onOpenVoice,
                    color = PureWhite,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, HairlineOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("attendant_voice_sale_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = "Voice Assistant",
                            tint = CobaltPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Speak Sale or Check Stock (English / Pidgin)",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = InkSecondary
                        )
                    }
                }
            }
        }

        // Today's Shift Activity (Quantities Only — No Costs, Margins, or Delete Controls)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Today's Shift Activity",
                        style = MaterialTheme.typography.titleLarge,
                        color = InkPrimary
                    )
                    Text(
                        text = "${activityRows.size} Entries",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkSecondary
                    )
                }

                Surface(
                    color = PureWhite,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, HairlineOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("attendant_shift_count_card")
                ) {
                    Column {
                        activityRows.forEachIndexed { idx, row ->
                            if (idx > 0) {
                                HorizontalDivider(color = HairlineOutline)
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
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = row.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = InkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = row.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = row.qtyLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (row.isWarning) OnWarningContainer else InkPrimary,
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

private data class ShiftActivityUiItem(
    val timestampMs: Long,
    val title: String,
    val subtitle: String,
    val qtyLabel: String,
    val isWarning: Boolean
)

@Composable
private fun AttendantActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBoxColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        color = PureWhite,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, HairlineOutline),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 84.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBoxColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(26.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = InkSecondary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun ExceptionMiniCard(
    label: String,
    value: String,
    detail: String,
    isAlert: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        color = PureWhite,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (isAlert) WarningGold.copy(alpha = 0.45f) else HairlineOutline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = InkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (isAlert) CrimsonAlert else InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall,
                color = InkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AuditGroupRow(audit: AuditLogEntity, showFinancials: Boolean) {
    val isMatch = audit.varianceUnits == 0
    val chainStatus = AuditChainStatus.fromLabel(
        audit.auditChainStatus.ifBlank {
            AuditChainStatus.compute(audit.varianceUnits, audit.synced).label
        }
    )
    val badgeBg = when (chainStatus) {
        AuditChainStatus.VERIFIED -> EmeraldContainer
        AuditChainStatus.VARIANCE_FLAGGED -> CrimsonContainer
        AuditChainStatus.QUEUED -> WarningContainer
    }
    val badgeFg = when (chainStatus) {
        AuditChainStatus.VERIFIED -> OnEmeraldContainer
        AuditChainStatus.VARIANCE_FLAGGED -> OnCrimsonContainer
        AuditChainStatus.QUEUED -> OnWarningContainer
    }
    val varianceLabel = when {
        audit.varianceUnits == 0 -> "Matched"
        audit.varianceUnits > 0 -> "+${audit.varianceUnits} Units"
        else -> "${audit.varianceUnits} Units"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp)
            .testTag("audit_feed_card_${audit.id}"),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        StockImageThumbnail(
            imageRef = audit.imageUriOrDrawable,
            contentDescription = "Audit Photo for ${audit.skuName}",
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, HairlineOutline, RoundedCornerShape(12.dp))
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = audit.skuName,
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                Surface(
                    color = badgeBg,
                    shape = CircleShape
                ) {
                    Text(
                        text = chainStatus.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeFg,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            val valueDetail = if (!isMatch && showFinancials) {
                "$varianceLabel · Book ${audit.bookStockAtAudit} vs ${audit.confirmedPhysicalCount} · ${NairaFormatter.format(audit.varianceValueNaira)}"
            } else {
                "$varianceLabel · Book ${audit.bookStockAtAudit} vs ${audit.confirmedPhysicalCount}"
            }
            Text(
                text = valueDetail,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isMatch) InkPrimary else CrimsonAlert,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (audit.varianceReason.isNotBlank() || audit.voiceNoteOrEvidence.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (audit.varianceReason.isNotBlank()) {
                        Surface(
                            color = SurfaceLow,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, HairlineOutline)
                        ) {
                            Text(
                                text = audit.varianceReason,
                                style = MaterialTheme.typography.labelSmall,
                                color = InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (audit.voiceNoteOrEvidence.isNotBlank()) {
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = "Evidence note attached",
                            tint = CobaltPrimary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = audit.voiceNoteOrEvidence,
                            style = MaterialTheme.typography.labelSmall,
                            color = InkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.VerifiedUser,
                    contentDescription = null,
                    tint = if (chainStatus == AuditChainStatus.VERIFIED) EmeraldVerified else InkSecondary,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "${audit.staffName} · ${NairaFormatter.formatRelativeTime(audit.timestampMs)} · ",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = "GPS",
                    tint = InkSecondary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = audit.gpsCoordinates.substringBefore(","),
                    style = MaterialTheme.typography.labelMedium,
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
