package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.local.SkuEntity
import com.example.data.model.AiOperationState
import com.example.data.model.AuditChainStatus
import com.example.data.model.ManagerPermissions
import com.example.data.model.StockCountAiResult
import com.example.data.model.UserRole
import com.example.data.model.VerticalPack
import com.example.ui.components.CameraXPreview
import com.example.ui.components.StatusDotBadge
import com.example.ui.components.StockImageThumbnail
import com.example.ui.components.imageProxyToBitmap
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.ControlOutline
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
import com.example.util.BitmapHelper
import com.example.util.NairaFormatter

private val VARIANCE_REASONS = listOf("Damaged", "Unlogged Sale", "Recount", "Supplier Short", "Theft")

@Composable
fun CameraAuditScreen(
    role: UserRole,
    permissions: ManagerPermissions,
    skus: List<SkuEntity>,
    auditAiState: AiOperationState<StockCountAiResult>,
    gpsStamp: Pair<String, Boolean>,
    deviceStampId: String,
    activeVerticalPack: VerticalPack = VerticalPack.CEMENT_BUILDING,
    isOnline: Boolean = true,
    onRunVisionCount: (Bitmap) -> Unit,
    onRefreshGps: () -> Unit,
    onOpenWaybillIntake: (() -> Unit)? = null,
    onOpenVoice: (() -> Unit)? = null,
    onClose: () -> Unit,
    onSubmitAudit: (
        skuId: String,
        aiDetectedCount: Int,
        confirmedPhysicalCount: Int,
        aiExplanation: String,
        confidenceScore: Int,
        lightingFlag: Boolean,
        imageBitmap: Bitmap?,
        fallbackDrawableKey: String?,
        varianceReason: String,
        voiceNoteOrEvidence: String
    ) -> Unit
) {
    val canSeeFinancials = role == UserRole.OWNER || permissions.viewFinancialValues
    val canAccessWaybill = role == UserRole.OWNER || (role == UserRole.MANAGER && permissions.allowIntakeOcr)
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var torchEnabled by remember { mutableStateOf(false) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }

    var showAuditSheet by remember { mutableStateOf(false) }
    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var sampleDrawableKey by remember { mutableStateOf<String?>(null) }
    var selectedSku by remember(skus) { mutableStateOf(skus.firstOrNull()) }
    var skuMenuExpanded by remember { mutableStateOf(false) }
    var topModeMenuExpanded by remember { mutableStateOf(false) }

    var confirmedCount by remember { mutableIntStateOf(0) }
    var aiCount by remember { mutableIntStateOf(0) }
    var aiExplanation by remember { mutableStateOf("Manual yard verification count.") }
    var aiConfidence by remember { mutableIntStateOf(100) }
    var lightingFlag by remember { mutableStateOf(false) }
    var selectedVarianceReason by remember { mutableStateOf("Damaged") }
    var evidenceNote by remember { mutableStateOf("") }

    BackHandler {
        if (showAuditSheet) {
            showAuditSheet = false
            capturedBitmap = null
            sampleDrawableKey = null
        } else {
            onClose()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val bmp = BitmapHelper.decodeScaledBitmapFromUri(context, uri)
            if (bmp != null) {
                capturedBitmap = bmp
                sampleDrawableKey = null
                showAuditSheet = true
                onRunVisionCount(bmp)
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onRefreshGps()
    }

    LaunchedEffect(skus) {
        if (selectedSku == null || skus.none { it.id == selectedSku?.id }) {
            selectedSku = skus.firstOrNull()
            confirmedCount = selectedSku?.currentBookStock ?: 0
        }
    }

    LaunchedEffect(auditAiState) {
        if (auditAiState is AiOperationState.Success) {
            val res = auditAiState.data
            aiCount = res.detectedCount
            confirmedCount = res.detectedCount
            aiExplanation = res.rowColumnExplanation
            aiConfidence = res.confidenceScore
            lightingFlag = res.lightingOrObstructionFlag

            val hint = (res.matchedSkuHint + " " + res.detectedItemName).lowercase()
            val match = skus.firstOrNull { sku ->
                val tokens = sku.name.lowercase().split(" ").filter { it.length >= 4 }
                tokens.any { it in hint }
            }
            if (match != null) {
                selectedSku = match
            }
            showAuditSheet = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(InkPrimary)
    ) {
        // Full-bleed Viewfinder Layer (Captured photo, Live CameraX, or clean dark fallback)
        when {
            capturedBitmap != null -> {
                Image(
                    bitmap = capturedBitmap!!.asImageBitmap(),
                    contentDescription = "Captured stock audit photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            hasCameraPermission -> {
                CameraXPreview(
                    context = context,
                    lifecycleOwner = lifecycleOwner,
                    torchEnabled = torchEnabled,
                    onImageCaptureReady = { imageCapture = it },
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Image(
                    painter = painterResource(id = R.drawable.img_sample_cement_stack),
                    contentDescription = "Sample stock yard preview",
                    contentScale = ContentScale.Crop,
                    alpha = 0.48f,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Subtle dark scrim for top & bottom controls legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            InkPrimary.copy(alpha = 0.55f),
                            Color.Transparent,
                            InkPrimary.copy(alpha = 0.45f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Floating Camera Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onClose,
                    color = InkPrimary.copy(alpha = 0.55f),
                    shape = CircleShape,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("audit_close_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close camera",
                            tint = PureWhite,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Box {
                    Surface(
                        onClick = { topModeMenuExpanded = true },
                        color = InkPrimary.copy(alpha = 0.55f),
                        shape = CircleShape,
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${selectedSku?.category?.substringBefore(" ") ?: "Bay A"} · Stack Audit",
                                style = MaterialTheme.typography.labelMedium,
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Filled.ArrowDropDown,
                                contentDescription = "Switch item or audit mode",
                                tint = PureWhite,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = topModeMenuExpanded,
                        onDismissRequest = { topModeMenuExpanded = false }
                    ) {
                        if (canAccessWaybill && onOpenWaybillIntake != null) {
                            DropdownMenuItem(
                                text = { Text("Switch to Waybill OCR Intake") },
                                onClick = {
                                    topModeMenuExpanded = false
                                    onOpenWaybillIntake()
                                }
                            )
                            HorizontalDivider()
                        }
                        skus.forEach { sku ->
                            DropdownMenuItem(
                                text = { Text("${sku.name} (${sku.currentBookStock} ${sku.retailUnitName}s)") },
                                onClick = {
                                    selectedSku = sku
                                    if (auditAiState !is AiOperationState.Success) {
                                        confirmedCount = sku.currentBookStock
                                    }
                                    topModeMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                Surface(
                    onClick = { torchEnabled = !torchEnabled },
                    color = if (torchEnabled) CobaltPrimary else InkPrimary.copy(alpha = 0.55f),
                    shape = CircleShape,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("audit_flash_toggle")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (torchEnabled) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                            contentDescription = "Toggle flash",
                            tint = PureWhite,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Camera permission pill in clean top bar area (never collides with center brackets)
            if (!hasCameraPermission && capturedBitmap == null && !showAuditSheet) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Surface(
                        onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                        color = CobaltPrimary.copy(alpha = 0.92f),
                        shape = CircleShape,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("audit_camera_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = null,
                                tint = PureWhite,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Enable Live Camera",
                                style = MaterialTheme.typography.labelLarge,
                                color = PureWhite
                            )
                        }
                    }
                }
            }

            if (!showAuditSheet) {
                // CAPTURE MODE: Framing Brackets + Quick Source Pills + Single 68dp Shutter Button
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Spacer(Modifier.height(8.dp))

                    Box(
                        modifier = Modifier
                            .width(270.dp)
                            .height(150.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CornerFramingGuides(modifier = Modifier.fillMaxSize())

                        if (auditAiState is AiOperationState.Loading) {
                            Surface(
                                color = InkPrimary.copy(alpha = 0.78f),
                                shape = CircleShape
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = PureWhite,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Counting stack units…",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PureWhite
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Vertical-pack-adaptive quick-source fallback rail (Gallery, Samples, Manual Count)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ViewfinderPill(
                                label = "Gallery",
                                icon = Icons.Filled.PhotoLibrary,
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                testTag = "audit_upload_button"
                            )
                            activeVerticalPack.sampleLabels.forEach { (label, key) ->
                                val drawableRes = when (key) {
                                    "drawable:img_sample_beverage_crates" -> R.drawable.img_sample_beverage_crates
                                    "drawable:img_sample_waybill" -> R.drawable.img_sample_waybill
                                    else -> R.drawable.img_sample_cement_stack
                                }
                                val tagSuffix = key.substringAfter("drawable:")
                                ViewfinderPill(
                                    label = label,
                                    onClick = {
                                        val bmp = BitmapHelper.decodeScaledBitmapFromResource(context, drawableRes)
                                        if (bmp != null) {
                                            capturedBitmap = bmp
                                            sampleDrawableKey = key
                                            showAuditSheet = true
                                            onRunVisionCount(bmp)
                                        }
                                    },
                                    testTag = "audit_sample_$tagSuffix"
                                )
                            }
                            ViewfinderPill(
                                label = "Manual Count",
                                icon = Icons.Filled.Edit,
                                onClick = {
                                    capturedBitmap = null
                                    sampleDrawableKey = selectedSku?.sampleDrawableKey
                                    aiCount = 0
                                    confirmedCount = selectedSku?.currentBookStock ?: 0
                                    aiExplanation = "Manual yard verification count."
                                    showAuditSheet = true
                                },
                                testTag = "audit_manual_entry_button"
                            )
                        }

                        // Single Circular 68dp Shutter Button (only shown in Capture Mode)
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(PureWhite.copy(alpha = 0.28f))
                                .border(2.dp, PureWhite, CircleShape)
                                .clickable(enabled = auditAiState !is AiOperationState.Loading) {
                                    if (hasCameraPermission) {
                                        val capture = imageCapture
                                        if (capture != null) {
                                            capture.takePicture(
                                                ContextCompat.getMainExecutor(context),
                                                object : ImageCapture.OnImageCapturedCallback() {
                                                    override fun onCaptureSuccess(image: ImageProxy) {
                                                        val bmp = imageProxyToBitmap(image)
                                                        image.close()
                                                        if (bmp != null) {
                                                            capturedBitmap = bmp
                                                            sampleDrawableKey = null
                                                            showAuditSheet = true
                                                            onRunVisionCount(bmp)
                                                        }
                                                    }

                                                    override fun onError(exception: ImageCaptureException) {
                                                        // Keep viewfinder open if capture fails
                                                    }
                                                }
                                            )
                                        }
                                    } else {
                                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                }
                                .padding(5.dp)
                                .testTag("audit_snap_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(PureWhite)
                            )
                        }
                    }
                }
            } else {
                // CONFIRMATION SHEET MODE: Clean unobstructed photo above, iOS bottom sheet below
                Spacer(modifier = Modifier.weight(1f))

                val activeSku = selectedSku
                val unitLabel = activeSku?.retailUnitName ?: "Unit"
                val bookStock = activeSku?.currentBookStock ?: 0
                val variance = confirmedCount - bookStock
                val varianceValue = variance * (activeSku?.costPriceNaira ?: 0.0)

                Surface(
                    color = PureWhite,
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    shadowElevation = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Drag Handle
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(ControlOutline)
                                .align(Alignment.CenterHorizontally)
                        )

                        // Detected Item + 48dp Captured Thumbnail + Retake
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (capturedBitmap != null) {
                                Image(
                                    bitmap = capturedBitmap!!.asImageBitmap(),
                                    contentDescription = "Captured stack photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(1.dp, HairlineOutline, RoundedCornerShape(12.dp))
                                )
                            } else {
                                StockImageThumbnail(
                                    imageRef = sampleDrawableKey ?: activeSku?.sampleDrawableKey ?: "drawable:img_sample_cement_stack",
                                    contentDescription = activeSku?.name ?: "Stock photo",
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(1.dp, HairlineOutline, RoundedCornerShape(12.dp))
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable { skuMenuExpanded = true }
                                                .padding(vertical = 2.dp)
                                                .testTag("audit_sku_selector")
                                        ) {
                                            Text(
                                                text = activeSku?.name ?: "Select Stock Item",
                                                style = MaterialTheme.typography.titleLarge,
                                                color = InkPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Icon(
                                                imageVector = Icons.Filled.ArrowDropDown,
                                                contentDescription = "Change item",
                                                tint = InkSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }

                                        DropdownMenu(
                                            expanded = skuMenuExpanded,
                                            onDismissRequest = { skuMenuExpanded = false }
                                        ) {
                                            skus.forEach { sku ->
                                                DropdownMenuItem(
                                                    text = { Text("${sku.name} • Book: ${sku.currentBookStock} ${sku.retailUnitName}s") },
                                                    onClick = {
                                                        selectedSku = sku
                                                        if (auditAiState !is AiOperationState.Success) {
                                                            confirmedCount = sku.currentBookStock
                                                        }
                                                        skuMenuExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                showAuditSheet = false
                                                capturedBitmap = null
                                                sampleDrawableKey = null
                                            }
                                            .padding(horizontal = 10.dp)
                                            .testTag("audit_retake_button")
                                    ) {
                                        Text(
                                            text = "Retake",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = CobaltPrimary
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = when (auditAiState) {
                                            is AiOperationState.Success ->
                                                "AI Count: ${auditAiState.data.detectedCount} ${unitLabel}s · ${auditAiState.data.confidenceScore}%"
                                            is AiOperationState.Loading ->
                                                "Analyzing stack rows…"
                                            is AiOperationState.Error ->
                                                auditAiState.message
                                            AiOperationState.Idle ->
                                                "Manual count · Adjust below"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (auditAiState is AiOperationState.Error) OnCrimsonContainer else InkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )

                                    when (auditAiState) {
                                        is AiOperationState.Success -> StatusDotBadge(
                                            text = if (auditAiState.data.confidenceScore >= 85) "High Match" else "${auditAiState.data.confidenceScore}% Match",
                                            containerColor = EmeraldContainer,
                                            contentColor = OnEmeraldContainer,
                                            dotColor = EmeraldVerified
                                        )
                                        is AiOperationState.Loading -> StatusDotBadge(
                                            text = "Counting",
                                            containerColor = CobaltContainer,
                                            contentColor = OnCobaltContainer,
                                            dotColor = CobaltPrimary
                                        )
                                        else -> StatusDotBadge(
                                            text = "Manual",
                                            containerColor = SurfaceLow,
                                            contentColor = InkSecondary,
                                            borderColor = HairlineOutline
                                        )
                                    }
                                }
                            }
                        }

                        if (lightingFlag) {
                            Surface(
                                color = WarningContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Low visibility detected — verify hidden stack layers before locking.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OnWarningContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }

                        // Tactile Stepper Around Bold Editable Count
                        Surface(
                            color = SurfaceLow,
                            shape = RoundedCornerShape(16.dp),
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
                                Surface(
                                    onClick = { confirmedCount = (confirmedCount - 1).coerceAtLeast(0) },
                                    color = PureWhite,
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, HairlineOutline),
                                    shadowElevation = 1.dp,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("audit_count_minus_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Remove,
                                            contentDescription = "Decrease count",
                                            tint = InkPrimary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "$confirmedCount",
                                        style = MaterialTheme.typography.displaySmall,
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = "${unitLabel}s Counted",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = InkSecondary
                                    )
                                }

                                Surface(
                                    onClick = { confirmedCount += 1 },
                                    color = PureWhite,
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, HairlineOutline),
                                    shadowElevation = 1.dp,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("audit_count_plus_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = "Increase count",
                                            tint = InkPrimary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Live Comparison Strip: AI Count vs. Expected Book vs. Variance + Audit Chain Badge
                        val chainPreview = AuditChainStatus.compute(variance, synced = isOnline)
                        val chainBg = when (chainPreview) {
                            AuditChainStatus.VERIFIED -> EmeraldContainer
                            AuditChainStatus.VARIANCE_FLAGGED -> CrimsonContainer
                            AuditChainStatus.QUEUED -> WarningContainer
                        }
                        val chainFg = when (chainPreview) {
                            AuditChainStatus.VERIFIED -> OnEmeraldContainer
                            AuditChainStatus.VARIANCE_FLAGGED -> OnCrimsonContainer
                            AuditChainStatus.QUEUED -> OnWarningContainer
                        }
                        val varianceBg = when {
                            variance == 0 -> EmeraldContainer
                            variance < 0 -> CrimsonContainer
                            else -> WarningContainer
                        }
                        val varianceFg = when {
                            variance == 0 -> OnEmeraldContainer
                            variance < 0 -> OnCrimsonContainer
                            else -> OnWarningContainer
                        }
                        val varianceText = when {
                            variance == 0 -> "0 ${unitLabel}s"
                            variance > 0 -> "+$variance ${unitLabel}s"
                            canSeeFinancials -> "$variance (${NairaFormatter.format(varianceValue)})"
                            else -> "$variance ${unitLabel}s"
                        }

                        Surface(
                            color = SurfaceLow,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, HairlineOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "AI Detected",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkSecondary
                                        )
                                        Text(
                                            text = if (aiCount > 0) "$aiCount ${unitLabel}s" else "Manual",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = CobaltPrimary
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "Expected (Book)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkSecondary
                                        )
                                        Text(
                                            text = "$bookStock ${unitLabel}s",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = InkPrimary
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "Variance",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkSecondary
                                        )
                                        Surface(color = varianceBg, shape = CircleShape) {
                                            Text(
                                                text = varianceText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = varianceFg,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(color = HairlineOutline)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Receipt Audit-Chain Tag",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkSecondary
                                    )
                                    StatusDotBadge(
                                        text = chainPreview.label,
                                        containerColor = chainBg,
                                        contentColor = chainFg,
                                        dotColor = chainFg
                                    )
                                }
                            }
                        }

                        // Voice Note / OCR Evidence Input
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .imePadding(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = evidenceNote,
                                onValueChange = { evidenceNote = it.take(240) },
                                label = { Text("Voice / OCR evidence note (optional)") },
                                placeholder = { Text("e.g., 2 torn bags near gate, waybill #442") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("audit_evidence_input")
                            )
                            if (onOpenVoice != null) {
                                Surface(
                                    onClick = onOpenVoice,
                                    color = CobaltContainer,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("audit_evidence_voice_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Mic,
                                            contentDescription = "Dictate evidence note",
                                            tint = CobaltPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Conditional Variance Reason Chips (Shown only when variance != 0)
                        if (variance != 0) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("variance_reasons_section")
                            ) {
                                Text(
                                    text = "Variance Reason (Required)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InkSecondary
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    VARIANCE_REASONS.forEach { reason ->
                                        val isActive = selectedVarianceReason == reason
                                        Surface(
                                            onClick = { selectedVarianceReason = reason },
                                            color = if (isActive) CobaltContainer else PureWhite,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(
                                                width = 1.dp,
                                                color = if (isActive) CobaltPrimary else HairlineOutline
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("variance_reason_${reason.lowercase().replace(" ", "_")}")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                            ) {
                                                Text(
                                                    text = reason,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                                                    color = if (isActive) OnCobaltContainer else InkPrimary,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Immutable Audit Stamp Caption (Tap to refresh live GPS)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    val fine = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.ACCESS_FINE_LOCATION
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (!fine) {
                                        locationPermissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    } else {
                                        onRefreshGps()
                                    }
                                }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VerifiedUser,
                                contentDescription = "Audit Verification Stamp",
                                tint = if (gpsStamp.second) EmeraldVerified else InkSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "${if (gpsStamp.second) "GPS Verified" else "Pin GPS"} · ${gpsStamp.first.substringBefore(",")} · ${role.staffName} · ${deviceStampId.takeLast(4)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = InkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Primary Confirm & Lock Audit Button
                        Button(
                            onClick = {
                                val sku = activeSku ?: return@Button
                                val finalExplanation = if (variance != 0) {
                                    "$aiExplanation [Reason: $selectedVarianceReason]"
                                } else {
                                    aiExplanation
                                }
                                onSubmitAudit(
                                    sku.id,
                                    if (aiCount > 0) aiCount else confirmedCount,
                                    confirmedCount,
                                    finalExplanation,
                                    aiConfidence,
                                    lightingFlag,
                                    capturedBitmap,
                                    sampleDrawableKey,
                                    if (variance != 0) selectedVarianceReason else "",
                                    evidenceNote.trim()
                                )
                                evidenceNote = ""
                                showAuditSheet = false
                                capturedBitmap = null
                                sampleDrawableKey = null
                            },
                            enabled = activeSku != null,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CobaltPrimary,
                                contentColor = PureWhite
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("submit_immutable_audit_button")
                        ) {
                            Text(
                                text = "Confirm & Lock Audit",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CornerFramingGuides(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = 2.5.dp.toPx()
        val len = 24.dp.toPx()
        val w = size.width
        val h = size.height
        val color = Color.White.copy(alpha = 0.9f)

        // Top-Left
        drawLine(color, Offset(0f, 0f), Offset(len, 0f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(0f, 0f), Offset(0f, len), strokeWidth = stroke, cap = StrokeCap.Round)
        // Top-Right
        drawLine(color, Offset(w, 0f), Offset(w - len, 0f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(w, 0f), Offset(w, len), strokeWidth = stroke, cap = StrokeCap.Round)
        // Bottom-Left
        drawLine(color, Offset(0f, h), Offset(len, h), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(0f, h), Offset(0f, h - len), strokeWidth = stroke, cap = StrokeCap.Round)
        // Bottom-Right
        drawLine(color, Offset(w, h), Offset(w - len, h), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(w, h), Offset(w, h - len), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
private fun ViewfinderPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        color = InkPrimary.copy(alpha = 0.62f),
        shape = CircleShape,
        border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.25f)),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = PureWhite,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = PureWhite,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
