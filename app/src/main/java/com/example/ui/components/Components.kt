package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.data.model.IndustryTemplate
import com.example.data.model.UserRole
import com.example.ui.ROUTE_COMMAND
import com.example.ui.ROUTE_COUNTER
import com.example.ui.ROUTE_INTAKE
import com.example.ui.ROUTE_PLANS
import com.example.ui.ROUTE_RESTOCK
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.FieldCanvas
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.OnWarningContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SegmentedTrack
import com.example.ui.theme.SurfaceLow
import com.example.ui.theme.WarningContainer
import com.example.ui.theme.WarningGold
import com.example.ui.viewmodel.SyncStatusState
import java.io.File
import java.util.Calendar

@Composable
fun AppleSegmentedControl(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    leadingIcons: List<ImageVector?>? = null,
    testTags: List<String>? = null
) {
    Surface(
        color = SegmentedTrack,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items.forEachIndexed { idx, label ->
                val selected = idx == selectedIndex
                val icon = leadingIcons?.getOrNull(idx)
                val tag = testTags?.getOrNull(idx) ?: "segment_$idx"
                Surface(
                    onClick = { onSelect(idx) },
                    color = if (selected) PureWhite else Color.Transparent,
                    shape = RoundedCornerShape(8.dp),
                    shadowElevation = if (selected) 1.dp else 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .testTag(tag)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (icon != null && selected) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = CobaltPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = InkPrimary,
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
fun StatusDotBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    dotColor: Color? = null,
    borderColor: Color? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = containerColor,
        shape = CircleShape,
        border = borderColor?.let { BorderStroke(1.dp, it) },
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun StockLensTopChrome(
    currentRoute: String?,
    role: UserRole,
    ownerEmail: String,
    activePlanLabel: String,
    hasOwnerPin: Boolean,
    selectedTemplate: IndustryTemplate,
    activeBusinessName: String = selectedTemplate.depotName,
    activeBranchName: String = "",
    activeVerticalShortName: String = selectedTemplate.shortName,
    syncStatus: SyncStatusState,
    canUseVoice: Boolean,
    onSelectRole: (UserRole) -> Unit,
    onOpenVoice: () -> Unit,
    onOpenManagerPermissions: () -> Unit,
    onChangeOwnerPin: () -> Unit,
    onOpenStorefront: () -> Unit,
    onOpenWaybillIntake: () -> Unit,
    onOpenPlans: () -> Unit,
    onBackToOverview: () -> Unit,
    onSelectTemplate: (IndustryTemplate) -> Unit,
    onOpenWorkspaceSwitcher: () -> Unit = {},
    onSyncClick: () -> Unit,
    onToggleOfflineSim: () -> Unit,
    onResetDemo: () -> Unit,
    onSignOut: () -> Unit
) {
    var moreMenuOpen by remember { mutableStateOf(false) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }
    var showRoleMenuForAttendant by remember { mutableStateOf(false) }

    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            containerColor = PureWhite,
            title = { Text("Restore Demo Store Data?", color = InkPrimary) },
            text = {
                Text(
                    text = "This replaces current SKUs, sales ledger, audits, and credit balances with the starter demo dataset.",
                    color = InkSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirmDialog = false
                        onResetDemo()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert, contentColor = PureWhite),
                    modifier = Modifier.testTag("confirm_reset_demo_button")
                ) {
                    Text("Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Surface(
        color = FieldCanvas.copy(alpha = 0.96f),
        contentColor = InkPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (currentRoute) {
                    ROUTE_COUNTER -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Ledger",
                                style = MaterialTheme.typography.headlineLarge,
                                color = InkPrimary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OfflineStatusPill(
                                    syncStatus = syncStatus,
                                    onClick = onSyncClick,
                                    onLongToggle = onToggleOfflineSim
                                )
                                if (canUseVoice) {
                                    VoiceHeaderButton(onClick = onOpenVoice)
                                }
                                OverflowStoreMenuButton(
                                    moreMenuOpen = moreMenuOpen,
                                    onOpenChange = { moreMenuOpen = it },
                                    role = role,
                                    ownerEmail = ownerEmail,
                                    activePlanLabel = activePlanLabel,
                                    hasOwnerPin = hasOwnerPin,
                                    onOpenManagerPermissions = onOpenManagerPermissions,
                                    onChangeOwnerPin = onChangeOwnerPin,
                                    onOpenStorefront = onOpenStorefront,
                                    onOpenWaybillIntake = onOpenWaybillIntake,
                                    onOpenPlans = onOpenPlans,
                                    onRequestResetDemo = { showResetConfirmDialog = true },
                                    onSignOut = onSignOut
                                )
                            }
                        }
                    }
                    ROUTE_PLANS -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Plans",
                                style = MaterialTheme.typography.headlineLarge,
                                color = InkPrimary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${role.label} View",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InkSecondary
                                )
                                OfflineStatusPill(
                                    syncStatus = syncStatus,
                                    onClick = onSyncClick,
                                    onLongToggle = onToggleOfflineSim
                                )
                            }
                        }
                    }
                    ROUTE_INTAKE, ROUTE_RESTOCK -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                IconButton(
                                    onClick = onBackToOverview,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back",
                                        tint = InkPrimary
                                    )
                                }
                                Text(
                                    text = if (currentRoute == ROUTE_INTAKE) {
                                        "Waybill Intake & Suppliers"
                                    } else {
                                        "Storefront & Restock"
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OfflineStatusPill(
                                syncStatus = syncStatus,
                                onClick = onSyncClick,
                                onLongToggle = onToggleOfflineSim
                            )
                        }
                    }
                    else -> {
                        // ROUTE_COMMAND (Overview): Clean Apple HIG Owner/Manager OR Attendant Header
                        if (role == UserRole.ATTENDANT) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (activeBranchName.isNotBlank()) {
                                            "$activeBusinessName · $activeBranchName"
                                        } else {
                                            activeBusinessName
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = InkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        OfflineStatusPill(
                                            syncStatus = syncStatus,
                                            onClick = onSyncClick,
                                            onLongToggle = onToggleOfflineSim
                                        )
                                        if (canUseVoice) {
                                            VoiceHeaderButton(onClick = onOpenVoice)
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusDotBadge(
                                        text = shiftPeriodLabel(),
                                        containerColor = EmeraldContainer,
                                        contentColor = OnEmeraldContainer,
                                        dotColor = EmeraldVerified
                                    )

                                    Box {
                                        Surface(
                                            onClick = { showRoleMenuForAttendant = true },
                                            color = Color.Transparent,
                                            shape = CircleShape,
                                            modifier = Modifier.testTag("attendant_staff_view_badge")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Lock,
                                                    contentDescription = "Staff View — Tap to unlock Owner Mode",
                                                    tint = InkSecondary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = "Staff View",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = InkSecondary
                                                )
                                                Icon(
                                                    imageVector = Icons.Filled.ArrowDropDown,
                                                    contentDescription = null,
                                                    tint = InkSecondary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        DropdownMenu(
                                            expanded = showRoleMenuForAttendant,
                                            onDismissRequest = { showRoleMenuForAttendant = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Unlock Owner Mode (PIN)") },
                                                leadingIcon = { Icon(Icons.Filled.LockOpen, contentDescription = null) },
                                                onClick = {
                                                    showRoleMenuForAttendant = false
                                                    onSelectRole(UserRole.OWNER)
                                                },
                                                modifier = Modifier.testTag("role_owner_button")
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Switch to Manager View") },
                                                leadingIcon = { Icon(Icons.Filled.AdminPanelSettings, contentDescription = null) },
                                                onClick = {
                                                    showRoleMenuForAttendant = false
                                                    onSelectRole(UserRole.MANAGER)
                                                },
                                                modifier = Modifier.testTag("role_manager_button")
                                            )
                                            HorizontalDivider()
                                            DropdownMenuItem(
                                                text = { Text("Sign Out") },
                                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null) },
                                                onClick = {
                                                    showRoleMenuForAttendant = false
                                                    onSignOut()
                                                }
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = "${timeGreeting()}, Chinedu",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = InkPrimary
                                )
                            }
                        } else {
                            // Owner & Manager Overview Header — Compact Business + Branch + Sync Switcher
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = onOpenWorkspaceSwitcher,
                                    color = Color.Transparent,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("template_dropdown_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(vertical = 4.dp, horizontal = 2.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f, fill = false)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = activeBusinessName,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = InkPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                Icon(
                                                    imageVector = Icons.Filled.ArrowDropDown,
                                                    contentDescription = "Switch business or branch",
                                                    tint = InkSecondary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Text(
                                                text = if (activeBranchName.isNotBlank()) {
                                                    "$activeBranchName · $activeVerticalShortName"
                                                } else {
                                                    activeVerticalShortName
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = InkSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    OfflineStatusPill(
                                        syncStatus = syncStatus,
                                        onClick = onSyncClick,
                                        onLongToggle = onToggleOfflineSim
                                    )
                                    if (canUseVoice) {
                                        VoiceHeaderButton(onClick = onOpenVoice)
                                    }
                                    OverflowStoreMenuButton(
                                        moreMenuOpen = moreMenuOpen,
                                        onOpenChange = { moreMenuOpen = it },
                                        role = role,
                                        ownerEmail = ownerEmail,
                                        activePlanLabel = activePlanLabel,
                                        hasOwnerPin = hasOwnerPin,
                                        onOpenManagerPermissions = onOpenManagerPermissions,
                                        onChangeOwnerPin = onChangeOwnerPin,
                                        onOpenStorefront = onOpenStorefront,
                                        onOpenWaybillIntake = onOpenWaybillIntake,
                                        onOpenPlans = onOpenPlans,
                                        onRequestResetDemo = { showResetConfirmDialog = true },
                                        onSignOut = onSignOut
                                    )
                                }
                            }

                            // Segmented Role Switcher (Owner | Manager | Attendant)
                            val roles = UserRole.entries
                            val selectedRoleIdx = roles.indexOf(role).coerceAtLeast(0)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                AppleSegmentedControl(
                                    items = roles.map { it.label },
                                    selectedIndex = selectedRoleIdx,
                                    onSelect = { idx -> onSelectRole(roles[idx]) },
                                    leadingIcons = listOf(Icons.Filled.LockOpen, null, null),
                                    testTags = roles.map { "role_${it.name.lowercase()}_button" }
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.VerifiedUser,
                                            contentDescription = null,
                                            tint = InkSecondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (role == UserRole.OWNER) {
                                                "Owner PIN required to unlock after switching to Staff"
                                            } else {
                                                "Manager View • Owner controls visible totals & actions"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    if (role == UserRole.OWNER) {
                                        Text(
                                            text = "Manager Access",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CobaltPrimary,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable { onOpenManagerPermissions() }
                                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                                .testTag("manager_access_button")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = HairlineOutline)
        }
    }
}

@Composable
private fun VoiceHeaderButton(onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("open_voice_assistant_fab")
    ) {
        Surface(
            color = CobaltContainer,
            shape = CircleShape,
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.Mic,
                    contentDescription = "Talk to StockLens Voice Assistant",
                    tint = CobaltPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun OverflowStoreMenuButton(
    moreMenuOpen: Boolean,
    onOpenChange: (Boolean) -> Unit,
    role: UserRole,
    ownerEmail: String,
    activePlanLabel: String,
    hasOwnerPin: Boolean,
    onOpenManagerPermissions: () -> Unit,
    onChangeOwnerPin: () -> Unit,
    onOpenStorefront: () -> Unit,
    onOpenWaybillIntake: () -> Unit,
    onOpenPlans: () -> Unit,
    onRequestResetDemo: () -> Unit,
    onSignOut: () -> Unit
) {
    Box {
        IconButton(
            onClick = { onOpenChange(true) },
            modifier = Modifier
                .size(48.dp)
                .testTag("top_more_menu_button")
        ) {
            Icon(
                imageVector = Icons.Filled.MoreHoriz,
                contentDescription = "Store Options",
                tint = InkPrimary
            )
        }
        DropdownMenu(
            expanded = moreMenuOpen,
            onDismissRequest = { onOpenChange(false) }
        ) {
            if (ownerEmail.isNotBlank()) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = ownerEmail,
                            style = MaterialTheme.typography.labelSmall,
                            color = InkSecondary
                        )
                    },
                    onClick = { onOpenChange(false) },
                    enabled = false
                )
                HorizontalDivider()
            }
            DropdownMenuItem(
                text = { Text("Storefront & Buyer Shop") },
                leadingIcon = { Icon(Icons.Filled.Storefront, contentDescription = null) },
                onClick = {
                    onOpenChange(false)
                    onOpenStorefront()
                },
                modifier = Modifier.testTag("menu_open_storefront")
            )
            DropdownMenuItem(
                text = { Text("Waybill Intake & Suppliers") },
                leadingIcon = { Icon(Icons.Filled.DocumentScanner, contentDescription = null) },
                onClick = {
                    onOpenChange(false)
                    onOpenWaybillIntake()
                },
                modifier = Modifier.testTag("menu_open_intake")
            )
            DropdownMenuItem(
                text = { Text("Manager Access Controls") },
                leadingIcon = { Icon(Icons.Filled.AdminPanelSettings, contentDescription = null) },
                onClick = {
                    onOpenChange(false)
                    onOpenManagerPermissions()
                }
            )
            if (role == UserRole.OWNER) {
                DropdownMenuItem(
                    text = { Text("Plans ($activePlanLabel)") },
                    leadingIcon = { Icon(Icons.Filled.CheckCircle, contentDescription = null) },
                    onClick = {
                        onOpenChange(false)
                        onOpenPlans()
                    },
                    modifier = Modifier.testTag("menu_open_plans")
                )
                DropdownMenuItem(
                    text = { Text(if (hasOwnerPin) "Change Owner PIN" else "Set Owner PIN") },
                    leadingIcon = { Icon(Icons.Filled.Key, contentDescription = null) },
                    onClick = {
                        onOpenChange(false)
                        onChangeOwnerPin()
                    },
                    modifier = Modifier.testTag("menu_owner_pin")
                )
                if (BuildConfig.DEBUG) {
                    DropdownMenuItem(
                        text = { Text("Restore Demo Store Data") },
                        leadingIcon = { Icon(Icons.Filled.Refresh, contentDescription = null) },
                        onClick = {
                            onOpenChange(false)
                            onRequestResetDemo()
                        },
                        modifier = Modifier.testTag("reset_demo_button")
                    )
                }
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text("Sign Out") },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null) },
                onClick = {
                    onOpenChange(false)
                    onSignOut()
                },
                modifier = Modifier.testTag("sign_out_menu_item")
            )
        }
    }
}

private fun timeGreeting(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }
}

private fun shiftPeriodLabel(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when {
        hour < 12 -> "Morning Shift"
        hour < 17 -> "Afternoon Shift"
        else -> "Evening Shift"
    }
}

@Composable
fun OfflineStatusPill(
    syncStatus: SyncStatusState,
    onClick: () -> Unit,
    onLongToggle: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    val (bg, fg, dot, label) = when {
        !syncStatus.effectiveOnline -> Quad(
            WarningContainer,
            OnWarningContainer,
            WarningGold,
            if (syncStatus.pendingCount > 0) "Offline · ${syncStatus.pendingCount}" else "Offline Mode"
        )
        syncStatus.pendingCount > 0 -> Quad(
            CobaltContainer,
            CobaltPrimary,
            CobaltPrimary,
            "Syncing (${syncStatus.pendingCount})"
        )
        else -> Quad(
            EmeraldContainer,
            OnEmeraldContainer,
            EmeraldVerified,
            "Saved Locally"
        )
    }

    Box {
        Surface(
            onClick = { menuExpanded = true },
            color = bg,
            shape = CircleShape,
            modifier = Modifier.testTag("offline_sync_pill")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dot)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = fg,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false }
        ) {
            if (syncStatus.pendingCount > 0 && syncStatus.effectiveOnline) {
                DropdownMenuItem(
                    text = { Text("Sync Pending Queue Now") },
                    onClick = {
                        menuExpanded = false
                        onClick()
                    },
                    leadingIcon = { Icon(Icons.Filled.Sync, contentDescription = null) }
                )
            }
            DropdownMenuItem(
                text = {
                    Text(if (syncStatus.simulatedOffline) "Go Back Online" else "Test Offline Mode")
                },
                onClick = {
                    menuExpanded = false
                    onLongToggle()
                },
                leadingIcon = {
                    Icon(
                        if (syncStatus.simulatedOffline) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                        contentDescription = null
                    )
                }
            )
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun KpiMetricCard(
    title: String,
    value: String,
    subtitle: String? = null,
    secondarySubtitle: String? = null,
    valueColor: Color = InkPrimary,
    subtitleColor: Color = InkSecondary,
    isHero: Boolean = false,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, HairlineOutline),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = InkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = if (isHero) {
                    MaterialTheme.typography.displaySmall
                } else {
                    MaterialTheme.typography.headlineMedium
                },
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank() || !secondarySubtitle.isNullOrBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = subtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!secondarySubtitle.isNullOrBlank()) {
                        Text(
                            text = secondarySubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = subtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StockImageThumbnail(
    imageRef: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    when {
        imageRef == "drawable:img_sample_cement_stack" -> {
            Image(
                painter = painterResource(id = R.drawable.img_sample_cement_stack),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = modifier
            )
        }
        imageRef == "drawable:img_sample_beverage_crates" -> {
            Image(
                painter = painterResource(id = R.drawable.img_sample_beverage_crates),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = modifier
            )
        }
        imageRef == "drawable:img_sample_waybill" -> {
            Image(
                painter = painterResource(id = R.drawable.img_sample_waybill),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = modifier
            )
        }
        imageRef.startsWith("/") -> {
            AsyncImage(
                model = File(imageRef),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = modifier
            )
        }
        else -> {
            Image(
                painter = painterResource(id = R.drawable.img_sample_cement_stack),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = modifier
            )
        }
    }
}

@Composable
fun CameraOrUploadCaptureCard(
    title: String,
    subtitle: String,
    capturedBitmap: Bitmap?,
    sampleButtons: List<Pair<String, Int>>,
    onBitmapCaptured: (Bitmap, String?) -> Unit,
    onUseSampleDrawable: (Int, String) -> Unit,
    analyzeButtonText: String,
    isAnalyzing: Boolean,
    onAnalyzeClick: () -> Unit,
    testTagPrefix: String
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var showLiveCamera by remember { mutableStateOf(false) }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) {
            showLiveCamera = true
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val bmp = com.example.util.BitmapHelper.decodeScaledBitmapFromUri(context, uri)
            if (bmp != null) {
                showLiveCamera = false
                onBitmapCaptured(bmp, null)
            }
        }
    }

    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }

    Card(
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, HairlineOutline),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(InkPrimary),
                contentAlignment = Alignment.Center
            ) {
                when {
                    showLiveCamera && hasCameraPermission -> {
                        CameraXPreview(
                            context = context,
                            lifecycleOwner = lifecycleOwner,
                            torchEnabled = false,
                            onImageCaptureReady = { imageCapture = it }
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Button(
                                onClick = {
                                    val capture = imageCapture ?: return@Button
                                    capture.takePicture(
                                        ContextCompat.getMainExecutor(context),
                                        object : ImageCapture.OnImageCapturedCallback() {
                                            override fun onCaptureSuccess(image: ImageProxy) {
                                                val bmp = imageProxyToBitmap(image)
                                                image.close()
                                                if (bmp != null) {
                                                    showLiveCamera = false
                                                    onBitmapCaptured(bmp, null)
                                                }
                                            }

                                            override fun onError(exception: ImageCaptureException) {
                                                showLiveCamera = false
                                            }
                                        }
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("${testTagPrefix}_snap_button")
                            ) {
                                Icon(Icons.Filled.CameraAlt, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Take Photo")
                            }
                        }
                    }
                    capturedBitmap != null -> {
                        Image(
                            bitmap = capturedBitmap.asImageBitmap(),
                            contentDescription = "Captured Photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            color = InkPrimary.copy(alpha = 0.78f),
                            shape = CircleShape,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = EmeraldVerified,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Ready",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PureWhite
                                )
                            }
                        }
                    }
                    else -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = "Camera Viewfinder Ready",
                                tint = PureWhite.copy(alpha = 0.72f),
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Use camera, upload a photo, or pick a sample below",
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (hasCameraPermission) {
                            showLiveCamera = !showLiveCamera
                        } else {
                            permissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("${testTagPrefix}_camera_button")
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (showLiveCamera) "Close Cam" else "Camera")
                }

                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            androidx.activity.result.PickVisualMediaRequest(
                                ActivityResultContracts.PickVisualMedia.ImageOnly
                            )
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("${testTagPrefix}_upload_button")
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Gallery")
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Sample:",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkSecondary
                )
                sampleButtons.forEach { (label, resId) ->
                    Surface(
                        onClick = {
                            showLiveCamera = false
                            onUseSampleDrawable(resId, label)
                        },
                        color = SurfaceLow,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, HairlineOutline),
                        modifier = Modifier.testTag("${testTagPrefix}_sample_${label.lowercase().replace(" ", "_")}")
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = InkPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            Button(
                onClick = onAnalyzeClick,
                enabled = capturedBitmap != null && !isAnalyzing,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CobaltPrimary,
                    contentColor = PureWhite
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("${testTagPrefix}_analyze_button")
            ) {
                Text(
                    text = if (isAnalyzing) "Reading image…" else analyzeButtonText,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
fun CameraXPreview(
    context: Context,
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    torchEnabled: Boolean = false,
    onImageCaptureReady: (ImageCapture) -> Unit,
    modifier: Modifier = Modifier
) {
    val previewView = remember { PreviewView(context) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }

    LaunchedEffect(boundCamera, torchEnabled) {
        val cam = boundCamera ?: return@LaunchedEffect
        runCatching {
            if (cam.cameraInfo.hasFlashUnit()) {
                cam.cameraControl.enableTorch(torchEnabled)
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        cameraProviderFuture.addListener({
            runCatching {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build()
                onImageCaptureReady(capture)
                cameraProvider.unbindAll()
                boundCamera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    capture
                )
            }
        }, executor)
        onDispose {
            runCatching {
                cameraProviderFuture.get().unbindAll()
            }
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier.fillMaxSize()
    )
}

fun imageProxyToBitmap(image: ImageProxy): Bitmap? {
    return try {
        val buffer = image.planes[0].buffer
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        val rotation = image.imageInfo.rotationDegrees
        if (rotation != 0) {
            val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        } else {
            decoded
        }
    } catch (_: Exception) {
        null
    }
}
