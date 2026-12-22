package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.local.SkuEntity
import com.example.data.model.BuyerChatMessage
import com.example.data.model.BuyerShopConfig
import com.example.data.model.IndustryTemplate
import com.example.data.model.UserRole
import com.example.ui.theme.DeepSlateNavy
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.FieldCanvas
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.OnSafetyAmberContainer
import com.example.ui.theme.OnWarningContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SafetyAmber
import com.example.ui.theme.SafetyAmberContainer
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.WarningContainer
import com.example.util.NairaFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuyerShopPreviewSheet(
    template: IndustryTemplate,
    config: BuyerShopConfig,
    skus: List<SkuEntity>,
    initialSkuId: String?,
    staffRole: UserRole,
    messages: List<BuyerChatMessage>,
    isLoading: Boolean,
    onSendMessage: (String) -> Unit,
    onReserveOrder: (sku: SkuEntity, quantity: Int, buyerName: String, staffRef: String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedSku by remember(skus, initialSkuId) {
        mutableStateOf(
            initialSkuId?.let { id -> skus.firstOrNull { it.id == id } } ?: skus.firstOrNull()
        )
    }
    var reserveQty by remember { mutableIntStateOf(2) }
    var buyerName by remember { mutableStateOf("Tunde Adeyemi") }
    var chatInput by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = FieldCanvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = template.depotName,
                            style = MaterialTheme.typography.titleLarge,
                            color = DeepSlateNavy,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Filled.Verified,
                            contentDescription = "Verified Shop",
                            tint = EmeraldVerified,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = "Buyer Shop Preview • Ref: ?ref=${staffRole.refSlug} • Buffer: ${config.safetyStockBuffer} units",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close buyer preview")
                }
            }

            // Live Buffered Availability Cards
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                skus.forEach { sku ->
                    val sellable = (sku.currentBookStock - config.safetyStockBuffer).coerceAtLeast(0)
                    val isSelected = selectedSku?.id == sku.id
                    Card(
                        onClick = { selectedSku = sku },
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) SafetyAmberContainer else PureWhite
                        ),
                        border = BorderStroke(1.dp, if (isSelected) SafetyAmber else SubtleBorder),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .width(195.dp)
                            .testTag("buyer_shop_sku_${sku.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StockImageThumbnail(
                                imageRef = sku.sampleDrawableKey ?: "drawable:img_sample_cement_stack",
                                contentDescription = sku.name,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(78.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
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
                                color = DeepSlateNavy
                            )
                            Surface(
                                color = if (sellable > 0) EmeraldContainer else WarningContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = if (sellable > 0) "$sellable Ready Today" else "Call to Confirm",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (sellable > 0) OnEmeraldContainer else OnWarningContainer,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Quick Reservation Card
            selectedSku?.let { sku ->
                val sellable = (sku.currentBookStock - config.safetyStockBuffer).coerceAtLeast(0)
                Card(
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, SubtleBorder),
                    shape = RoundedCornerShape(16.dp),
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Reserve ${sku.name}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = DeepSlateNavy,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Available after ${config.safetyStockBuffer}-unit buffer: $sellable ${sku.retailUnitName}s",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilledTonalIconButton(
                                    onClick = { reserveQty = (reserveQty - 1).coerceAtLeast(1) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Filled.Remove, contentDescription = "Decrease quantity")
                                }
                                Text(
                                    text = "$reserveQty",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = DeepSlateNavy
                                )
                                FilledTonalIconButton(
                                    onClick = { reserveQty = (reserveQty + 1).coerceAtMost(sellable.coerceAtLeast(1)) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "Increase quantity")
                                }
                            }
                        }

                        OutlinedTextField(
                            value = buyerName,
                            onValueChange = { buyerName = it },
                            label = { Text("Buyer Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                onReserveOrder(sku, reserveQty, buyerName, staffRole.refSlug)
                            },
                            enabled = sellable > 0,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SafetyAmber,
                                contentColor = PureWhite
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("buyer_shop_reserve_button")
                        ) {
                            Icon(Icons.Filled.ShoppingBag, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            val total = reserveQty * sku.sellingPriceNaira
                            Text("Reserve Order • ${NairaFormatter.format(total)}")
                        }
                    }
                }
            }

            // Live AI Shopping Agent Chat
            Card(
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, SubtleBorder),
                shape = RoundedCornerShape(16.dp),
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
                        Text(
                            text = "Buyer Shop Assistant",
                            style = MaterialTheme.typography.titleSmall,
                            color = DeepSlateNavy
                        )
                        Surface(
                            color = if (config.aiAgentEnabled) EmeraldContainer else WarningContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = if (config.aiAgentEnabled) "AI Active" else "Paused",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (config.aiAgentEnabled) OnEmeraldContainer else OnWarningContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    // Quick Buyer Prompts (English & Pidgin)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val quickPrompts = listOf(
                            "How much for 5 units?",
                            "Abeg how many dey ground today?",
                            "Can I get discount or credit?"
                        )
                        quickPrompts.forEach { prompt ->
                            OutlinedButton(
                                onClick = { onSendMessage(prompt) },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(prompt, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    HorizontalDivider(color = SubtleBorder)

                    // Messages
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        messages.forEach { msg ->
                            val bg = when {
                                msg.escalated -> WarningContainer
                                msg.isBuyer -> SafetyAmberContainer
                                else -> FieldCanvas
                            }
                            val fg = when {
                                msg.escalated -> OnWarningContainer
                                msg.isBuyer -> OnSafetyAmberContainer
                                else -> DeepSlateNavy
                            }
                            Surface(
                                color = bg,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = if (msg.isBuyer) "Buyer" else "Shop Assistant",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkSecondary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = fg
                                    )
                                }
                            }
                        }
                        if (isLoading) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(color = SafetyAmber, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text(
                                    text = "Checking live stock & price floor...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = chatInput,
                            onValueChange = { chatInput = it },
                            placeholder = { Text("Ask price or availability...") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("buyer_chat_input")
                        )
                        FilledTonalIconButton(
                            onClick = {
                                if (chatInput.isNotBlank()) {
                                    onSendMessage(chatInput)
                                    chatInput = ""
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("buyer_chat_send_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send buyer message")
                        }
                    }
                }
            }
        }
    }
}
