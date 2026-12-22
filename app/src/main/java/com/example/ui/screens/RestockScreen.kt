package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.SkuEntity
import com.example.data.model.BuyerShopConfig
import com.example.data.model.IndustryTemplate
import com.example.data.model.ManagerPermissions
import com.example.data.model.StoreDepartment
import com.example.data.model.SupplierReliabilitySummary
import com.example.data.model.SupplierTier
import com.example.data.model.UserRole
import com.example.ui.components.AppleSegmentedControl
import com.example.ui.components.StockImageThumbnail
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
import com.example.util.NairaFormatter
import com.example.util.ShareHelper
import kotlin.math.roundToInt

@Composable
fun RestockScreen(
    role: UserRole,
    permissions: ManagerPermissions,
    template: IndustryTemplate,
    skus: List<SkuEntity>,
    supplierReliabilities: List<SupplierReliabilitySummary>,
    buyerShopConfig: BuyerShopConfig,
    buildWhatsAppOrder: (List<SkuEntity>) -> String,
    onOpenShareSheet: (SkuEntity?) -> Unit,
    onOpenBuyerShopPreview: (String?) -> Unit,
    onOpenCustomSkuDialog: (SkuEntity?) -> Unit,
    onToggleAiShopAgent: (Boolean) -> Unit,
    onAdjustSafetyBuffer: (Int) -> Unit,
    onTogglePriceFloorLock: (Boolean) -> Unit,
    onToggleCreditEscalation: (Boolean) -> Unit,
    onToggleDepartment: (StoreDepartment) -> Unit,
    onCopiedToast: (String) -> Unit
) {
    val context = LocalContext.current
    val isOwner = role == UserRole.OWNER
    val canSeeFinancials = isOwner || (role == UserRole.MANAGER && permissions.viewFinancialValues)
    val canShareSocial = isOwner || role == UserRole.ATTENDANT ||
        (role == UserRole.MANAGER && permissions.allowWhatsappShare)

    var activeSubTab by remember { mutableIntStateOf(0) }
    var departmentFilter by remember { mutableStateOf<String?>(null) }

    val lowStockSkus = skus.filter { it.currentBookStock <= it.reorderPoint }
    val reconciledCount = skus.count { it.lastVerifiedCount == it.currentBookStock }
    val healthyStockCount = skus.count { it.currentBookStock > it.reorderPoint }
    val totalCount = skus.size.coerceAtLeast(1)

    val trustScoreRatio = ((reconciledCount * 0.6f + healthyStockCount * 0.4f) / totalCount.toFloat())
        .coerceIn(0f, 1f)
    val trustScorePercent = (trustScoreRatio * 100f).roundToInt()

    val categories = remember(skus) {
        skus.map { it.category }.distinct()
    }
    val filteredCatalog = remember(skus, departmentFilter) {
        if (departmentFilter == null) skus else skus.filter { it.category == departmentFilter }
    }
    val sortedCatalog = skus.sortedBy { if (it.currentBookStock <= it.reorderPoint) 0 else 1 }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Sub-tab switcher: Catalog & Share | AI Shop & Config | Restock
        item {
            AppleSegmentedControl(
                items = listOf("Catalog", "AI Shop", "Restock (${lowStockSkus.size})"),
                selectedIndex = activeSubTab,
                onSelect = { activeSubTab = it },
                testTags = listOf("mystore_tab_catalog", "mystore_tab_ai_shop", "mystore_tab_restock")
            )
        }

        when (activeSubTab) {
            0 -> {
                // Storefront & Social Share Hero Card
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, SubtleBorder),
                        shape = RoundedCornerShape(16.dp),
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = template.depotName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = DeepSlateNavy
                                    )
                                    Text(
                                        text = "${skus.size} verified items • Staff ref: ?ref=${role.refSlug}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary
                                    )
                                }
                                Surface(
                                    color = if (buyerShopConfig.aiAgentEnabled) EmeraldContainer else FieldCanvas,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = if (buyerShopConfig.aiAgentEnabled) "Shop Live" else "Shop Paused",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (buyerShopConfig.aiAgentEnabled) OnEmeraldContainer else InkSecondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (canShareSocial) {
                                    Button(
                                        onClick = { onOpenShareSheet(null) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SafetyAmber,
                                            contentColor = PureWhite
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("share_store_button")
                                    ) {
                                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Share Store", maxLines = 1)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onOpenBuyerShopPreview(null) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("preview_buyer_shop_top_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Buyer Shop", maxLines = 1)
                                }
                            }

                            if (isOwner) {
                                OutlinedButton(
                                    onClick = { onOpenCustomSkuDialog(null) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("add_custom_sku_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Add Custom Store Item")
                                }
                            }
                        }
                    }
                }

                // Category Filter Chips
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = departmentFilter == null,
                            onClick = { departmentFilter = null },
                            label = { Text("All (${skus.size})") }
                        )
                        categories.forEach { cat ->
                            FilterChip(
                                selected = departmentFilter == cat,
                                onClick = { departmentFilter = if (departmentFilter == cat) null else cat },
                                label = { Text(cat) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SafetyAmberContainer,
                                    selectedLabelColor = OnSafetyAmberContainer
                                )
                            )
                        }
                    }
                }

                // Catalog Item Cards with Verified Photo + Share Item CTA
                items(filteredCatalog, key = { "store_${it.id}" }) { sku ->
                    val sellable = (sku.currentBookStock - buyerShopConfig.safetyStockBuffer).coerceAtLeast(0)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, SubtleBorder),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mystore_sku_card_${sku.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StockImageThumbnail(
                                imageRef = sku.sampleDrawableKey ?: "drawable:img_sample_cement_stack",
                                contentDescription = sku.name,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = sku.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = DeepSlateNavy,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${NairaFormatter.format(sku.sellingPriceNaira)} / ${sku.retailUnitName}",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = SafetyAmber
                                )
                                Text(
                                    text = "$sellable ready • ${sku.countingMode}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (canShareSocial) {
                                    OutlinedButton(
                                        onClick = { onOpenShareSheet(sku) },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("share_item_button_${sku.id}")
                                    ) {
                                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Share", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                if (isOwner) {
                                    IconButton(
                                        onClick = { onOpenCustomSkuDialog(sku) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Edit,
                                            contentDescription = "Edit ${sku.name}",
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

            1 -> {
                // Opt-In Buyer AI Shopping Agent + Custom Store Configurator
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, SubtleBorder),
                        shape = RoundedCornerShape(16.dp),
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
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Storefront,
                                        contentDescription = null,
                                        tint = SafetyAmber,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "AI Shopping Agent",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = DeepSlateNavy
                                        )
                                        Text(
                                            text = "Answers buyer price & stock questions 24/7",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkSecondary
                                        )
                                    }
                                }
                                Switch(
                                    checked = buyerShopConfig.aiAgentEnabled,
                                    onCheckedChange = onToggleAiShopAgent,
                                    enabled = isOwner,
                                    modifier = Modifier.testTag("ai_shop_agent_switch")
                                )
                            }

                            if (!isOwner) {
                                Surface(
                                    color = FieldCanvas,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Filled.Lock, contentDescription = null, tint = InkSecondary, modifier = Modifier.size(14.dp))
                                        Text(
                                            text = "Owner-only controls. Switch to Owner (Oga Emeka) to change AI Shop rules.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkSecondary
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = SubtleBorder)

                            // Safety Stock Buffer Stepper
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Safety Stock Buffer",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = DeepSlateNavy
                                    )
                                    Text(
                                        text = "Hold back ${buyerShopConfig.safetyStockBuffer} units from online buyers to prevent overselling",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FilledTonalIconButton(
                                        onClick = { onAdjustSafetyBuffer(-1) },
                                        enabled = isOwner,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Filled.Remove, contentDescription = "Decrease buffer")
                                    }
                                    Text(
                                        text = "${buyerShopConfig.safetyStockBuffer}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = DeepSlateNavy
                                    )
                                    FilledTonalIconButton(
                                        onClick = { onAdjustSafetyBuffer(1) },
                                        enabled = isOwner,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = "Increase buffer")
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Price Floor Lock", style = MaterialTheme.typography.titleSmall, color = DeepSlateNavy)
                                    Text("Never allow AI discounts below margin floor", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                                }
                                Switch(
                                    checked = buyerShopConfig.priceFloorLocked,
                                    onCheckedChange = onTogglePriceFloorLock,
                                    enabled = isOwner
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Credit & Discount Escalation", style = MaterialTheme.typography.titleSmall, color = DeepSlateNavy)
                                    Text("Route credit/negotiations to Oga Emeka", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                                }
                                Switch(
                                    checked = buyerShopConfig.escalateCreditAndDiscount,
                                    onCheckedChange = onToggleCreditEscalation,
                                    enabled = isOwner
                                )
                            }

                            Button(
                                onClick = { onOpenBuyerShopPreview(null) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SafetyAmber,
                                    contentColor = PureWhite
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("launch_buyer_shop_preview_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Preview Buyer Shop & AI Chat")
                            }
                        }
                    }
                }

                // Multi-Department Custom Store Mix Card
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, SubtleBorder),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Store Departments",
                                style = MaterialTheme.typography.titleMedium,
                                color = DeepSlateNavy
                            )
                            Text(
                                text = "Mix departments for multi-category Nigerian shops",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StoreDepartment.entries.forEach { dept ->
                                    val active = dept in buyerShopConfig.enabledDepartments
                                    FilterChip(
                                        selected = active,
                                        onClick = { onToggleDepartment(dept) },
                                        enabled = isOwner,
                                        label = { Text(dept.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = SafetyAmberContainer,
                                            selectedLabelColor = OnSafetyAmberContainer
                                        )
                                    )
                                }
                            }
                            if (isOwner) {
                                OutlinedButton(
                                    onClick = { onOpenCustomSkuDialog(null) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Add Item with Bulk Conversion & Counting Mode")
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                // Restock Sub-Tab (Inventory Trust Score + Low-Stock Reorder List + Full Catalog Stock Overview)
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, SubtleBorder),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("inventory_trust_score_card")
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
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.VerifiedUser,
                                        contentDescription = "Inventory Trust Score",
                                        tint = if (trustScorePercent >= 80) EmeraldVerified else SafetyAmber,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Inventory Trust Score",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = DeepSlateNavy
                                    )
                                }
                                Text(
                                    text = "$trustScorePercent%",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (trustScorePercent >= 80) EmeraldVerified else DeepSlateNavy
                                )
                            }

                            LinearProgressIndicator(
                                progress = { trustScoreRatio },
                                color = if (trustScorePercent >= 80) EmeraldVerified else SafetyAmber,
                                trackColor = FieldCanvas,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50))
                            )

                            Text(
                                text = "$reconciledCount of ${skus.size} SKUs matched physical count • ${lowStockSkus.size} need reorder",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Low-Stock Reorder List",
                                style = MaterialTheme.typography.titleLarge,
                                color = DeepSlateNavy
                            )
                            Text(
                                text = "Items at or below safety threshold",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                        Surface(
                            color = if (lowStockSkus.isEmpty()) EmeraldContainer else WarningContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (lowStockSkus.isEmpty()) "All Good" else "${lowStockSkus.size} to order",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (lowStockSkus.isEmpty()) OnEmeraldContainer else OnWarningContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                supplierReliabilities.firstOrNull()?.let { topSupplier ->
                    item {
                        val atRiskSupplier = supplierReliabilities.firstOrNull { it.tier == SupplierTier.AT_RISK }
                        Surface(
                            color = PureWhite,
                            border = BorderStroke(1.dp, SubtleBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("restock_top_supplier_banner")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Top Supplier: ${topSupplier.supplierName}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = DeepSlateNavy,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        color = EmeraldContainer,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "${topSupplier.overallScore}/100 • ${topSupplier.tier.label}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = OnEmeraldContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${topSupplier.onTimePercent}% on-time (${topSupplier.avgDeliveryHours}h avg) • ${topSupplier.invoiceAccuracyPercent}% invoice accuracy",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                                if (atRiskSupplier != null) {
                                    Text(
                                        text = "Caution: ${atRiskSupplier.supplierName} rated ${atRiskSupplier.overallScore}/100 (verify count on delivery).",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CrimsonAlert
                                    )
                                }
                            }
                        }
                    }
                }

                if (lowStockSkus.isEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = PureWhite),
                            border = BorderStroke(1.dp, SubtleBorder),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = EmeraldVerified,
                                    modifier = Modifier.size(24.dp)
                                )
                                Column {
                                    Text(
                                        text = "All Stock Levels Healthy",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = DeepSlateNavy
                                    )
                                    Text(
                                        text = "Every SKU in this depot is currently above its reorder point.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary
                                    )
                                }
                            }
                        }
                    }
                } else {
                    if (canShareSocial) {
                        item {
                            Button(
                                onClick = {
                                    val orderText = buildWhatsAppOrder(lowStockSkus)
                                    ShareHelper.shareToWhatsAppOrChooser(context, orderText)
                                    onCopiedToast("Supplier reorder list prepared for WhatsApp.")
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SafetyAmber,
                                    contentColor = PureWhite
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("restock_whatsapp_all_button")
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Send WhatsApp Order to Supplier (${lowStockSkus.size})",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }

                    items(lowStockSkus, key = { "low_${it.id}" }) { sku ->
                        val suggestedQty = ((sku.reorderPoint * 2) - sku.currentBookStock).coerceAtLeast(sku.unitsPerBulk)
                        val estWholesaleCost = suggestedQty * sku.costPriceNaira

                        Card(
                            colors = CardDefaults.cardColors(containerColor = PureWhite),
                            border = BorderStroke(1.dp, WarningGold.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("restock_low_card_${sku.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = sku.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = DeepSlateNavy
                                        )
                                        Text(
                                            text = "${sku.skuCode} • Reorder at ${sku.reorderPoint} ${sku.retailUnitName}s",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkSecondary
                                        )
                                    }
                                    Surface(
                                        color = WarningContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                Icons.Filled.Warning,
                                                contentDescription = null,
                                                tint = OnWarningContainer,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "${sku.currentBookStock} left",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = OnWarningContainer,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(color = SubtleBorder)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "Suggested Order",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkSecondary
                                        )
                                        Text(
                                            text = "$suggestedQty ${sku.retailUnitName}s",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = DeepSlateNavy
                                        )
                                    }
                                    if (canSeeFinancials) {
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "Est. Wholesale",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = InkSecondary
                                            )
                                            Text(
                                                text = NairaFormatter.format(estWholesaleCost),
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = DeepSlateNavy
                                            )
                                        }
                                    }
                                }

                                if (canShareSocial) {
                                    OutlinedButton(
                                        onClick = {
                                            val msg = buildWhatsAppOrder(listOf(sku))
                                            ShareHelper.shareToWhatsAppOrChooser(context, msg)
                                            onCopiedToast("WhatsApp order ready for ${sku.name}.")
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("restock_order_single_${sku.id}")
                                    ) {
                                        Icon(Icons.Filled.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Send WhatsApp Order to Supplier")
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "All Tracked Stock (${skus.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = DeepSlateNavy
                    )
                }

                items(sortedCatalog, key = { it.id }) { sku ->
                    val isLow = sku.currentBookStock <= sku.reorderPoint
                    val hasVariance = sku.lastVerifiedCount != sku.currentBookStock
                    val fillRatio = (sku.currentBookStock.toFloat() / (sku.reorderPoint * 2).coerceAtLeast(1).toFloat())
                        .coerceIn(0.05f, 1f)

                    Card(
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, SubtleBorder),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                    Icon(
                                        imageVector = Icons.Filled.Inventory2,
                                        contentDescription = null,
                                        tint = if (isLow) WarningGold else InkSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = sku.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = DeepSlateNavy,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (canSeeFinancials) {
                                                "Sell ${NairaFormatter.format(sku.sellingPriceNaira)} • Cost ${NairaFormatter.format(sku.costPriceNaira)}"
                                            } else {
                                                "Price ${NairaFormatter.format(sku.sellingPriceNaira)} / ${sku.retailUnitName}"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkSecondary
                                        )
                                    }
                                }

                                Surface(
                                    color = if (hasVariance) CrimsonContainer else EmeraldContainer,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = if (hasVariance) "Variance" else "Matched",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (hasVariance) OnCrimsonContainer else OnEmeraldContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            LinearProgressIndicator(
                                progress = { fillRatio },
                                color = when {
                                    isLow -> CrimsonAlert
                                    hasVariance -> SafetyAmber
                                    else -> EmeraldVerified
                                },
                                trackColor = FieldCanvas,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(50))
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "On hand: ${sku.currentBookStock} ${sku.retailUnitName}s",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = DeepSlateNavy
                                )
                                Text(
                                    text = "Last verified: ${sku.lastVerifiedCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

    }
}
