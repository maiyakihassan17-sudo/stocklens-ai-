package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.BranchEntity
import com.example.data.local.BusinessEntity
import com.example.data.model.PlanEntitlements
import com.example.data.model.VerticalPack
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceLow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusinessOnboardingSheet(
    onDismiss: () -> Unit,
    onCreateBusiness: (
        name: String,
        verticalPack: VerticalPack,
        branchName: String,
        areaOrCity: String,
        bulkUnit: String,
        retailUnit: String,
        unitsPerBulk: Int,
        initialOwnerPin: String?
    ) -> Result<Unit>
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var step by remember { mutableStateOf(0) } // 0: Business & Pack, 1: Branch & Units, 2: Security PIN
    var businessName by remember { mutableStateOf("") }
    var selectedPack by remember { mutableStateOf(VerticalPack.CEMENT_BUILDING) }
    var branchName by remember { mutableStateOf("") }
    var areaOrCity by remember { mutableStateOf("") }
    var bulkUnit by remember { mutableStateOf(VerticalPack.CEMENT_BUILDING.defaultBulkUnit) }
    var retailUnit by remember { mutableStateOf(VerticalPack.CEMENT_BUILDING.defaultRetailUnit) }
    var unitsPerBulkText by remember { mutableStateOf(VerticalPack.CEMENT_BUILDING.defaultUnitsPerBulk.toString()) }
    var setPinNow by remember { mutableStateOf(false) }
    var pinText by remember { mutableStateOf("") }
    var pinConfirmText by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PureWhite,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "New Business Setup (60s)",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary
                    )
                    Text(
                        text = "Step ${step + 1} of 3 • Isolated ledger & sync partition",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Close setup", tint = InkSecondary)
                }
            }

            // Progress pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Business & Pack", "Branch & Units", "Owner PIN").forEachIndexed { idx, label ->
                    val active = idx == step
                    val done = idx < step
                    Surface(
                        color = when {
                            active -> CobaltPrimary
                            done -> EmeraldContainer
                            else -> SurfaceLow
                        },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                active -> PureWhite
                                done -> OnEmeraldContainer
                                else -> InkSecondary
                            },
                            fontWeight = if (active || done) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            when (step) {
                0 -> {
                    OutlinedTextField(
                        value = businessName,
                        onValueChange = {
                            businessName = it
                            errorMessage = null
                        },
                        label = { Text("Business / Store Name") },
                        placeholder = { Text("e.g., Emeka & Sons Depot") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_business_name_input")
                    )

                    Text(
                        text = "Choose a Vertical Pack",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = InkPrimary
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        VerticalPack.entries.forEach { pack ->
                            val selected = pack == selectedPack
                            Surface(
                                onClick = {
                                    selectedPack = pack
                                    bulkUnit = pack.defaultBulkUnit
                                    retailUnit = pack.defaultRetailUnit
                                    unitsPerBulkText = pack.defaultUnitsPerBulk.toString()
                                },
                                color = if (selected) CobaltContainer else SurfaceLow,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) CobaltPrimary else HairlineOutline
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .testTag("vertical_pack_${pack.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = pack.displayName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = InkPrimary
                                        )
                                        Text(
                                            text = "Default: 1 ${pack.defaultBulkUnit} = ${pack.defaultUnitsPerBulk} ${pack.defaultRetailUnit}s • Naira (₦)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkSecondary
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = CobaltPrimary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    OutlinedTextField(
                        value = branchName,
                        onValueChange = {
                            branchName = it
                            errorMessage = null
                        },
                        label = { Text("First Branch / Yard Name") },
                        placeholder = { Text("e.g., Main Yard or Lekki Annex") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_branch_name_input")
                    )

                    OutlinedTextField(
                        value = areaOrCity,
                        onValueChange = { areaOrCity = it },
                        label = { Text("Area / City") },
                        placeholder = { Text("e.g., Orile-Iganmu, Lagos") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "Unit Conversion Presets (${selectedPack.shortName})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = InkPrimary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        selectedPack.conversionPresets.forEach { (b, r, ratio) ->
                            val isActive = bulkUnit == b && retailUnit == r && unitsPerBulkText == ratio.toString()
                            Surface(
                                onClick = {
                                    bulkUnit = b
                                    retailUnit = r
                                    unitsPerBulkText = ratio.toString()
                                },
                                color = if (isActive) CobaltContainer else SurfaceLow,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (isActive) CobaltPrimary else HairlineOutline),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "1 $b = $ratio",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isActive) CobaltPrimary else InkPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = bulkUnit,
                            onValueChange = { bulkUnit = it },
                            label = { Text("Bulk Unit") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = retailUnit,
                            onValueChange = { retailUnit = it },
                            label = { Text("Retail Unit") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = unitsPerBulkText,
                            onValueChange = { unitsPerBulkText = it.filter(Char::isDigit).take(4) },
                            label = { Text("Count") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.8f)
                        )
                    }

                    Surface(
                        color = SurfaceLow,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, HairlineOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Default Currency Format",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkSecondary
                                )
                                Text(
                                    text = "Nigerian Naira (₦) • Tabular figures",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = InkPrimary
                                )
                            }
                            Text(
                                text = "₦8,900",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = CobaltPrimary
                            )
                        }
                    }
                }

                2 -> {
                    Surface(
                        color = SurfaceLow,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, HairlineOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Key, contentDescription = null, tint = CobaltPrimary)
                                    Column {
                                        Text(
                                            text = "Set Owner PIN Now",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = InkPrimary
                                        )
                                        Text(
                                            text = if (setPinNow) {
                                                "4–6 digits protecting this business"
                                            } else {
                                                "Deferred • You can set it before staff handover"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkSecondary
                                        )
                                    }
                                }
                                Switch(
                                    checked = setPinNow,
                                    onCheckedChange = {
                                        setPinNow = it
                                        errorMessage = null
                                    },
                                    colors = SwitchDefaults.colors(checkedTrackColor = CobaltPrimary)
                                )
                            }

                            if (setPinNow) {
                                OutlinedTextField(
                                    value = pinText,
                                    onValueChange = {
                                        pinText = it.filter(Char::isDigit).take(6)
                                        errorMessage = null
                                    },
                                    label = { Text("4–6 Digit Owner PIN") },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = pinConfirmText,
                                    onValueChange = {
                                        pinConfirmText = it.filter(Char::isDigit).take(6)
                                        errorMessage = null
                                    },
                                    label = { Text("Confirm Owner PIN") },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    // Summary card
                    Surface(
                        color = CobaltContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Workspace Summary",
                                style = MaterialTheme.typography.labelSmall,
                                color = CobaltPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = businessName.ifBlank { selectedPack.displayName },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = InkPrimary
                            )
                            Text(
                                text = "${branchName.ifBlank { "Main Depot" }} • ${areaOrCity.ifBlank { "Lagos" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                            Text(
                                text = "Pack: ${selectedPack.displayName} • 1 ${bulkUnit.ifBlank { selectedPack.defaultBulkUnit }} = ${unitsPerBulkText.toIntOrNull() ?: selectedPack.defaultUnitsPerBulk} ${retailUnit.ifBlank { selectedPack.defaultRetailUnit }}s",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                    }
                }
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = CrimsonAlert
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = {
                            step -= 1
                            errorMessage = null
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Back")
                    }
                }
                Button(
                    onClick = {
                        when (step) {
                            0 -> {
                                if (businessName.isBlank()) {
                                    errorMessage = "Enter a business or store name."
                                } else {
                                    step = 1
                                }
                            }
                            1 -> {
                                val ratio = unitsPerBulkText.toIntOrNull()
                                if (ratio == null || ratio < 1) {
                                    errorMessage = "Enter a valid unit conversion count (1 or more)."
                                } else {
                                    step = 2
                                }
                            }
                            2 -> {
                                if (setPinNow && (pinText.length !in 4..6 || pinText != pinConfirmText)) {
                                    errorMessage = "Enter matching 4–6 digit PINs, or turn off Set Owner PIN Now."
                                } else {
                                    val res = onCreateBusiness(
                                        businessName,
                                        selectedPack,
                                        branchName,
                                        areaOrCity,
                                        bulkUnit,
                                        retailUnit,
                                        unitsPerBulkText.toIntOrNull() ?: selectedPack.defaultUnitsPerBulk,
                                        if (setPinNow) pinText else null
                                    )
                                    res.onSuccess {
                                        onDismiss()
                                    }.onFailure { err ->
                                        errorMessage = err.message ?: "Could not create business."
                                    }
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary, contentColor = PureWhite),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 48.dp)
                        .testTag("onboarding_next_or_create_button")
                ) {
                    Text(if (step < 2) "Continue" else "Create Workspace")
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceSwitcherSheet(
    businesses: List<BusinessEntity>,
    allBranches: List<BranchEntity>,
    activeBusinessId: String,
    activeBranchId: String,
    entitlements: PlanEntitlements,
    canCreate: Boolean,
    onDismiss: () -> Unit,
    onSelectWorkspace: (businessId: String, branchId: String) -> Unit,
    onOpenNewBusiness: () -> Unit,
    onOpenAddBranch: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PureWhite,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Workspaces & Branches",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary
                    )
                    Text(
                        text = "${businesses.size} business(es) · ${allBranches.size} branch(es) • ${entitlements.summaryLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Close switcher", tint = InkSecondary)
                }
            }

            HorizontalDivider(color = HairlineOutline)

            businesses.forEach { biz ->
                val branches = allBranches.filter { it.businessId == biz.id }
                val pack = VerticalPack.fromId(biz.verticalPackId)
                Surface(
                    color = if (biz.id == activeBusinessId) SurfaceLow else PureWhite,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        width = if (biz.id == activeBusinessId) 1.5.dp else 1.dp,
                        color = if (biz.id == activeBusinessId) CobaltPrimary else HairlineOutline
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = if (biz.id == activeBusinessId) CobaltContainer else SurfaceLow,
                                shape = CircleShape,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Business,
                                        contentDescription = null,
                                        tint = if (biz.id == activeBusinessId) CobaltPrimary else InkSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = biz.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${pack.shortName} • 1 ${biz.defaultBulkUnit} = ${biz.defaultUnitsPerBulk} ${biz.defaultRetailUnit}s",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        branches.forEach { br ->
                            val isActive = biz.id == activeBusinessId && br.id == activeBranchId
                            Surface(
                                onClick = {
                                    onSelectWorkspace(biz.id, br.id)
                                    onDismiss()
                                },
                                color = if (isActive) CobaltContainer else PureWhite,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isActive) CobaltPrimary else HairlineOutline
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("switch_branch_${br.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = if (br.isPrimary) Icons.Filled.Store else Icons.Filled.LocationOn,
                                            contentDescription = null,
                                            tint = if (isActive) CobaltPrimary else InkSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = br.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                                                color = InkPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = br.cityOrArea,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = InkSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (isActive) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "Active branch",
                                            tint = CobaltPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (canCreate) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenAddBranch()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("add_branch_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Branch")
                    }
                    Button(
                        onClick = {
                            onDismiss()
                            onOpenNewBusiness()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary, contentColor = PureWhite),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("new_business_button")
                    ) {
                        Icon(Icons.Filled.AddBusiness, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("New Business")
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
fun AddBranchDialog(
    businessName: String,
    onDismiss: () -> Unit,
    onCreateBranch: (name: String, areaOrCity: String) -> Result<Unit>
) {
    var name by remember { mutableStateOf("") }
    var area by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = { Text("Add Branch", color = InkPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Create an isolated branch ledger under $businessName.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        error = null
                    },
                    label = { Text("Branch Name") },
                    placeholder = { Text("e.g., Ikeja Annex Yard") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = area,
                    onValueChange = { area = it },
                    label = { Text("City / Area") },
                    placeholder = { Text("e.g., Ikeja, Lagos") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = CrimsonAlert)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        error = "Enter a branch name."
                    } else {
                        onCreateBranch(name, area)
                            .onSuccess { onDismiss() }
                            .onFailure { error = it.message ?: "Unable to add branch." }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary, contentColor = PureWhite),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Add Branch")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        }
    )
}
