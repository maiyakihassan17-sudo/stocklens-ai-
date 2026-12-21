package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ManagerPermissions
import com.example.data.model.UserRole
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.OnWarningContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.WarningContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManagerPermissionsSheet(
    role: UserRole,
    ownerDisplayName: String,
    currentPermissions: ManagerPermissions,
    onSavePermissions: (ManagerPermissions) -> Unit,
    onSwitchToOwner: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember(currentPermissions) { mutableStateOf(currentPermissions) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PureWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = CobaltContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AdminPanelSettings,
                        contentDescription = null,
                        tint = CobaltPrimary,
                        modifier = Modifier.padding(8.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Manager Access Controls",
                        style = MaterialTheme.typography.titleLarge,
                        color = InkPrimary
                    )
                    Text(
                        text = "Choose what your Store Manager can view and do",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (role != UserRole.OWNER) {
                Surface(
                    color = WarningContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Filled.Lock,
                                contentDescription = null,
                                tint = OnWarningContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Switch to Owner Mode to edit Manager permissions",
                                style = MaterialTheme.typography.titleSmall,
                                color = OnWarningContainer
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onSwitchToOwner()
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("switch_to_owner_mode_button")
                        ) {
                            Text("Switch to Owner Mode")
                        }
                    }
                }
            } else {
                // Quick Presets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            draft = ManagerPermissions(
                                viewDashboard = false,
                                viewFinancialValues = false,
                                viewAuditHistory = false,
                                allowCameraAudit = true,
                                allowIntakeOcr = false,
                                allowPriceUpdates = false,
                                allowCounterSales = true,
                                viewCreditLedger = false,
                                allowWhatsappShare = false,
                                allowVoiceAssistant = false,
                                allowQuarantineOverride = false,
                                updatedByName = ownerDisplayName
                            )
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text("Strict Counter", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = {
                            draft = ManagerPermissions(
                                viewDashboard = true,
                                viewFinancialValues = false,
                                viewAuditHistory = true,
                                allowCameraAudit = true,
                                allowIntakeOcr = true,
                                allowPriceUpdates = false,
                                allowCounterSales = true,
                                viewCreditLedger = true,
                                allowWhatsappShare = false,
                                allowVoiceAssistant = true,
                                allowQuarantineOverride = false,
                                updatedByName = ownerDisplayName
                            )
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text("Floor Manager", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            val enabled = role == UserRole.OWNER

            Surface(
                color = MaterialTheme.colorScheme.background,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, HairlineOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Screens & Visibility",
                        style = MaterialTheme.typography.labelLarge,
                        color = InkPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    PermissionToggleRow(
                        title = "View Overview Dashboard",
                        subtitle = "Show stock alerts, totals and live activity",
                        checked = draft.viewDashboard,
                        enabled = enabled,
                        testTag = "perm_view_dashboard",
                        onCheckedChange = { draft = draft.copy(viewDashboard = it) }
                    )
                    HorizontalDivider(color = HairlineOutline)
                    PermissionToggleRow(
                        title = "View Naira Values & Cost Prices",
                        subtitle = "Show ₦ stock valuation, cost jumps, and margins",
                        checked = draft.viewFinancialValues,
                        enabled = enabled,
                        testTag = "perm_view_financials",
                        onCheckedChange = { draft = draft.copy(viewFinancialValues = it) }
                    )
                    HorizontalDivider(color = HairlineOutline)
                    PermissionToggleRow(
                        title = "View Audit History & Stock Ledger",
                        subtitle = "See past photo counts and inventory movement trail",
                        checked = draft.viewAuditHistory,
                        enabled = enabled,
                        testTag = "perm_view_audit_history",
                        onCheckedChange = { draft = draft.copy(viewAuditHistory = it) }
                    )
                    HorizontalDivider(color = HairlineOutline)
                    PermissionToggleRow(
                        title = "View Customer Credit Ledger",
                        subtitle = "See contractor balances and record repayments",
                        checked = draft.viewCreditLedger,
                        enabled = enabled,
                        testTag = "perm_view_credit",
                        onCheckedChange = { draft = draft.copy(viewCreditLedger = it) }
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.background,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, HairlineOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Store Actions & Voice",
                        style = MaterialTheme.typography.labelLarge,
                        color = InkPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    PermissionToggleRow(
                        title = "Run Camera Stock Audits",
                        subtitle = "Count stacks and submit verified logs",
                        checked = draft.allowCameraAudit,
                        enabled = enabled,
                        testTag = "perm_camera_audit",
                        onCheckedChange = { draft = draft.copy(allowCameraAudit = it) }
                    )
                    HorizontalDivider(color = HairlineOutline)
                    PermissionToggleRow(
                        title = "Scan Supplier Waybills (Intake)",
                        subtitle = "Log incoming stock and batch codes",
                        checked = draft.allowIntakeOcr,
                        enabled = enabled,
                        testTag = "perm_intake_ocr",
                        onCheckedChange = { draft = draft.copy(allowIntakeOcr = it) }
                    )
                    HorizontalDivider(color = HairlineOutline)
                    PermissionToggleRow(
                        title = "Record Counter Sales",
                        subtitle = "Log Cash, POS, Credit, and Damage write-offs",
                        checked = draft.allowCounterSales,
                        enabled = enabled,
                        testTag = "perm_counter_sales",
                        onCheckedChange = { draft = draft.copy(allowCounterSales = it) }
                    )
                    HorizontalDivider(color = HairlineOutline)
                    PermissionToggleRow(
                        title = "Adjust Counter Selling Prices",
                        subtitle = "Allow updating selling price after supplier hikes",
                        checked = draft.allowPriceUpdates,
                        enabled = enabled,
                        testTag = "perm_price_updates",
                        onCheckedChange = { draft = draft.copy(allowPriceUpdates = it) }
                    )
                    HorizontalDivider(color = HairlineOutline)
                    PermissionToggleRow(
                        title = "Release Quarantined Stock",
                        subtitle = "Override held waybill batches into active stock",
                        checked = draft.allowQuarantineOverride,
                        enabled = enabled,
                        testTag = "perm_quarantine_override",
                        onCheckedChange = { draft = draft.copy(allowQuarantineOverride = it) }
                    )
                    HorizontalDivider(color = HairlineOutline)
                    PermissionToggleRow(
                        title = "Share WhatsApp Briefs & Reminders",
                        subtitle = "Export daily store summaries and debt reminders",
                        checked = draft.allowWhatsappShare,
                        enabled = enabled,
                        testTag = "perm_whatsapp_share",
                        onCheckedChange = { draft = draft.copy(allowWhatsappShare = it) }
                    )
                    HorizontalDivider(color = HairlineOutline)
                    PermissionToggleRow(
                        title = "Talk to StockLens (Voice Assistant)",
                        subtitle = "Use hands-free voice queries for permitted sections",
                        checked = draft.allowVoiceAssistant,
                        enabled = enabled,
                        testTag = "perm_voice_assistant",
                        onCheckedChange = { draft = draft.copy(allowVoiceAssistant = it) }
                    )
                }
            }

            if (enabled) {
                Button(
                    onClick = {
                        onSavePermissions(draft.copy(updatedByName = ownerDisplayName))
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CobaltPrimary,
                        contentColor = PureWhite
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("save_manager_permissions_button")
                ) {
                    Text("Save Manager Access", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun PermissionToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = InkPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = PureWhite,
                checkedTrackColor = EmeraldVerified
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
