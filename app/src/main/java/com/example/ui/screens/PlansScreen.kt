package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BillingCycle
import com.example.data.model.ComingSoonFeature
import com.example.data.model.PlanCheckoutMethod
import com.example.data.model.PlanEntitlements
import com.example.data.model.SubscriptionPlanId
import com.example.data.model.SubscriptionUiState
import com.example.ui.components.AppleSegmentedControl
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.FieldCanvas
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.OnCobaltContainer
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceLow
import com.example.util.NairaFormatter

private data class PlanTierSpec(
    val id: SubscriptionPlanId,
    val title: String,
    val monthlyNaira: Double,
    val quarterlyMonthlyEquivNaira: Double,
    val quarterlyTotalNaira: Double,
    val isRecommended: Boolean,
    val ctaLabel: String,
    val includedNow: List<String>,
    val comingSoon: List<String>
)

private val PLAN_TIERS = listOf(
    PlanTierSpec(
        id = SubscriptionPlanId.STARTER,
        title = "Starter",
        monthlyNaira = 8500.0,
        quarterlyMonthlyEquivNaira = 7225.0,
        quarterlyTotalNaira = 21675.0,
        isRecommended = false,
        ctaLabel = "Choose Starter",
        includedNow = listOf(
            "1 Business · 1 Branch",
            "Camera Stock Audits & Audit Chain",
            "Sales & Credit Ledger",
            "Offline Sync & WhatsApp Summary"
        ),
        comingSoon = emptyList()
    ),
    PlanTierSpec(
        id = SubscriptionPlanId.GROWTH,
        title = "Growth",
        monthlyNaira = 22000.0,
        quarterlyMonthlyEquivNaira = 18700.0,
        quarterlyTotalNaira = 56100.0,
        isRecommended = true,
        ctaLabel = "Start Growth Plan",
        includedNow = listOf(
            "2 Businesses · Up to 3 Branches each",
            "Owner PIN & Staff Role Permissions",
            "Replacement-Cost Margin Alerts",
            "Voice & OCR Evidence Archive"
        ),
        comingSoon = listOf(
            "AI Buyer Shop Agent",
            "NAFDAC/SON Intake Check"
        )
    ),
    PlanTierSpec(
        id = SubscriptionPlanId.MULTI_BRANCH,
        title = "Multi-Branch",
        monthlyNaira = 50000.0,
        quarterlyMonthlyEquivNaira = 42500.0,
        quarterlyTotalNaira = 127500.0,
        isRecommended = false,
        ctaLabel = "Activate Multi-Branch",
        includedNow = listOf(
            "Unlimited Workspaces & Branches",
            "Cross-branch audit governance",
            "Dedicated depot onboarding"
        ),
        comingSoon = listOf(
            "Supplier Trust Scorecards"
        )
    )
)

@Composable
fun PlansScreen(
    subscriptionState: SubscriptionUiState,
    comingSoonFeatures: List<ComingSoonFeature>,
    onBack: () -> Unit,
    onSelectBillingCycle: (BillingCycle) -> Unit,
    onActivatePlan: (SubscriptionPlanId, PlanCheckoutMethod) -> Unit,
    onToggleNotifyFeature: (String) -> Unit,
    entitlements: PlanEntitlements = PlanEntitlements.forPlan(subscriptionState.activePlan),
    totalBusinessesCount: Int = 1,
    activeBusinessBranchesCount: Int = 1,
    totalBranchesCount: Int = 1,
    activeBusinessName: String = ""
) {
    BackHandler(onBack = onBack)

    var checkoutPlan by remember { mutableStateOf<PlanTierSpec?>(null) }
    var selectedCheckoutMethod by remember { mutableStateOf(PlanCheckoutMethod.BANK_TRANSFER) }

    checkoutPlan?.let { plan ->
        val amount = if (subscriptionState.billingCycle == BillingCycle.MONTHLY) {
            plan.monthlyNaira
        } else {
            plan.quarterlyTotalNaira
        }
        val periodLabel = if (subscriptionState.billingCycle == BillingCycle.MONTHLY) {
            "Monthly"
        } else {
            "Quarterly (Save 15%)"
        }

        AlertDialog(
            onDismissRequest = { checkoutPlan = null },
            containerColor = PureWhite,
            title = {
                Text(
                    text = "Activate ${plan.title}",
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        color = SurfaceLow,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, HairlineOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = periodLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InkSecondary
                                )
                                Text(
                                    text = "${plan.title} Plan",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkPrimary
                                )
                            }
                            Text(
                                text = NairaFormatter.format(amount),
                                style = MaterialTheme.typography.headlineMedium,
                                color = CobaltPrimary
                            )
                        }
                    }

                    Text(
                        text = "Select Activation Method",
                        style = MaterialTheme.typography.labelLarge,
                        color = InkPrimary
                    )

                    PlanCheckoutMethod.entries.forEach { method ->
                        val isSelected = selectedCheckoutMethod == method
                        Surface(
                            onClick = { selectedCheckoutMethod = method },
                            color = if (isSelected) CobaltContainer else PureWhite,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) CobaltPrimary else HairlineOutline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_method_${method.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (method == PlanCheckoutMethod.BANK_TRANSFER) {
                                        Icons.Filled.AccountBalance
                                    } else {
                                        Icons.Filled.CreditCard
                                    },
                                    contentDescription = null,
                                    tint = if (isSelected) CobaltPrimary else InkSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = method.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = method.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        color = EmeraldContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Closed Pilot Trial — No Payment Collected",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = OnEmeraldContainer
                            )
                            Text(
                                text = "Selecting a plan saves your preferred tier locally for onboarding — no money is transferred during pilot testing.",
                                style = MaterialTheme.typography.bodySmall,
                                color = OnEmeraldContainer
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onActivatePlan(plan.id, selectedCheckoutMethod)
                        checkoutPlan = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary, contentColor = PureWhite),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("confirm_plan_activation_button")
                ) {
                    Text("Confirm Plan")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { checkoutPlan = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Active Trial / Plan Banner + Workspace & Branch Usage
        item {
            val maxBizLabel = if (entitlements.maxBusinesses >= 999) "Unlimited" else entitlements.maxBusinesses.toString()
            val maxTotalBrLabel = if (entitlements.totalBranchesCap >= 999) "Unlimited" else entitlements.totalBranchesCap.toString()
            val maxBrPerBizLabel = if (entitlements.maxBranchesPerBusiness >= 999) "Unlimited" else entitlements.maxBranchesPerBusiness.toString()

            Surface(
                color = PureWhite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, HairlineOutline),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("plans_status_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(EmeraldVerified)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (subscriptionState.activePlan == SubscriptionPlanId.TRIAL) {
                                    "14-Day Free Trial — ${subscriptionState.trialDaysRemaining} days left"
                                } else {
                                    "${subscriptionState.activePlan.displayName} Active (${subscriptionState.billingCycle.label})"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = InkPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (activeBusinessName.isNotBlank()) {
                                Text(
                                    text = "Scoped to $activeBusinessName",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = HairlineOutline)

                    Surface(
                        color = SurfaceLow,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, HairlineOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("plans_workspace_usage_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Workspaces",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkSecondary
                                )
                                Text(
                                    text = "$totalBusinessesCount / $maxBizLabel",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = InkPrimary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "This Business",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkSecondary
                                )
                                Text(
                                    text = "$activeBusinessBranchesCount / $maxBrPerBizLabel br",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = InkPrimary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Total Branches",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkSecondary
                                )
                                Text(
                                    text = "$totalBranchesCount / $maxTotalBrLabel",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CobaltPrimary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }

        // Billing Interval Toggle
        item {
            val cycles = BillingCycle.entries
            val selectedCycleIdx = cycles.indexOf(subscriptionState.billingCycle).coerceAtLeast(0)
            AppleSegmentedControl(
                items = cycles.map { it.label },
                selectedIndex = selectedCycleIdx,
                onSelect = { idx -> onSelectBillingCycle(cycles[idx]) },
                testTags = cycles.map { "billing_cycle_${it.name.lowercase()}" }
            )
        }

        // 3 Minimal Pricing Cards
        items(PLAN_TIERS, key = { it.id.name }) { tier ->
            val isActivePlan = subscriptionState.activePlan == tier.id
            val displayMonthlyRate = if (subscriptionState.billingCycle == BillingCycle.MONTHLY) {
                tier.monthlyNaira
            } else {
                tier.quarterlyMonthlyEquivNaira
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(
                    width = if (tier.isRecommended || isActivePlan) 2.dp else 1.dp,
                    color = when {
                        isActivePlan -> EmeraldVerified
                        tier.isRecommended -> CobaltPrimary
                        else -> HairlineOutline
                    }
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("plan_card_${tier.id.name.lowercase()}")
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = tier.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isActivePlan) {
                                Surface(
                                    color = EmeraldContainer,
                                    shape = CircleShape
                                ) {
                                    Text(
                                        text = "Current",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OnEmeraldContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            } else if (tier.isRecommended) {
                                Surface(
                                    color = CobaltContainer,
                                    shape = CircleShape
                                ) {
                                    Text(
                                        text = "Recommended",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OnCobaltContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = "${NairaFormatter.format(displayMonthlyRate)}/mo",
                            style = MaterialTheme.typography.headlineMedium,
                            color = InkPrimary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        tier.includedNow.forEach { feature ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = CobaltPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = feature,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkSecondary
                                )
                            }
                        }

                        tier.comingSoon.forEach { futureItem ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Schedule,
                                        contentDescription = null,
                                        tint = InkSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = futureItem,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = InkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    color = FieldCanvas,
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, HairlineOutline)
                                ) {
                                    Text(
                                        text = "Coming Soon",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkSecondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (isActivePlan) {
                        OutlinedButton(
                            onClick = {},
                            enabled = false,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, HairlineOutline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("select_plan_${tier.id.name.lowercase()}")
                        ) {
                            Text("Active Plan", style = MaterialTheme.typography.labelLarge)
                        }
                    } else if (tier.isRecommended) {
                        Button(
                            onClick = { checkoutPlan = tier },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CobaltPrimary,
                                contentColor = PureWhite
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("select_plan_${tier.id.name.lowercase()}")
                        ) {
                            Text(
                                text = tier.ctaLabel,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = { checkoutPlan = tier },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = PureWhite,
                                contentColor = CobaltPrimary
                            ),
                            border = BorderStroke(1.dp, HairlineOutline),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("select_plan_${tier.id.name.lowercase()}")
                        ) {
                            Text(
                                text = tier.ctaLabel,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }

        // Most Requested Upcoming Features Voting Card
        item {
            val rankedFeatures = remember(comingSoonFeatures) {
                comingSoonFeatures.sortedByDescending { it.voteCount }
            }
            Surface(
                color = PureWhite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, HairlineOutline),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("most_requested_features_card")
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Most Requested Upcoming Tools",
                            style = MaterialTheme.typography.titleLarge,
                            color = InkPrimary
                        )
                        Text(
                            text = "Vote with Notify Me so we prioritize what your shop needs next.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }

                    rankedFeatures.forEachIndexed { idx, feature ->
                        if (idx > 0) HorizontalDivider(color = HairlineOutline)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = feature.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${feature.subtitle} · ${feature.voteCount} votes",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            OutlinedButton(
                                onClick = { onToggleNotifyFeature(feature.id) },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (feature.notifiedByUser) CobaltPrimary else HairlineOutline
                                ),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (feature.notifiedByUser) CobaltContainer else PureWhite,
                                    contentColor = CobaltPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("plans_notify_feature_${feature.id}")
                            ) {
                                Icon(
                                    imageVector = if (feature.notifiedByUser) {
                                        Icons.Filled.NotificationsActive
                                    } else {
                                        Icons.Filled.NotificationsNone
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.size(6.dp))
                                Text(
                                    text = if (feature.notifiedByUser) "Notified" else "Notify Me",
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
