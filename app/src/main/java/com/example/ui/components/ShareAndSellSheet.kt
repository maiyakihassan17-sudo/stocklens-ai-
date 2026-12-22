package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.SkuEntity
import com.example.data.model.CaptionLanguage
import com.example.data.model.IndustryTemplate
import com.example.data.model.SocialCardFormat
import com.example.data.model.UserRole
import com.example.ui.theme.DeepSlateNavy
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.FieldCanvas
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.OnSafetyAmberContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SafetyAmber
import com.example.ui.theme.SafetyAmberContainer
import com.example.ui.theme.SubtleBorder
import com.example.util.NairaFormatter
import com.example.util.ShareHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareAndSellSheet(
    sku: SkuEntity?,
    template: IndustryTemplate,
    role: UserRole,
    safetyBuffer: Int,
    inStockCount: Int,
    buildCaption: (SkuEntity?, CaptionLanguage, UserRole) -> String,
    buildLink: (String?, UserRole) -> String,
    onOpenBuyerShopPreview: (String?) -> Unit,
    onCopiedToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var cardFormat by remember { mutableStateOf(SocialCardFormat.STATUS_9_16) }
    var captionLang by remember { mutableStateOf(CaptionLanguage.ENGLISH) }

    val captionText = remember(sku, captionLang, role, template, safetyBuffer) {
        buildCaption(sku, captionLang, role)
    }
    val shopLink = remember(sku, role, template) {
        buildLink(sku?.id, role)
    }
    val sellableUnits = sku?.let { (it.currentBookStock - safetyBuffer).coerceAtLeast(0) } ?: 0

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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (sku != null) "Share & Sell Item" else "Share Storefront",
                        style = MaterialTheme.typography.titleLarge,
                        color = DeepSlateNavy
                    )
                    Text(
                        text = "Attributed to ${role.staffName} (?ref=${role.refSlug})",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close share sheet")
                }
            }

            // Card Aspect Ratio Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SocialCardFormat.entries.forEach { fmt ->
                    FilterChip(
                        selected = cardFormat == fmt,
                        onClick = { cardFormat = fmt },
                        label = { Text(fmt.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SafetyAmberContainer,
                            selectedLabelColor = OnSafetyAmberContainer
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("social_format_${fmt.name.lowercase()}")
                    )
                }
            }

            // Visual Social Card Preview
            val cardWidthModifier = if (cardFormat == SocialCardFormat.STATUS_9_16) {
                Modifier
                    .fillMaxWidth(0.68f)
                    .aspectRatio(9f / 14f)
            } else {
                Modifier
                    .fillMaxWidth(0.86f)
                    .aspectRatio(1f)
            }

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, SubtleBorder),
                    colors = CardDefaults.cardColors(containerColor = DeepSlateNavy),
                    modifier = cardWidthModifier
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        StockImageThumbnail(
                            imageRef = sku?.sampleDrawableKey ?: "drawable:img_sample_cement_stack",
                            contentDescription = sku?.name ?: template.depotName,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Black.copy(alpha = 0.45f),
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.85f)
                                        )
                                    )
                                )
                        )

                        // Top Verified Badge
                        Surface(
                            color = EmeraldContainer,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = null,
                                    tint = EmeraldVerified,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Verified In-Stock Today",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OnEmeraldContainer,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        // Bottom Price + Depot Info Overlay
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = template.depotName,
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = sku?.name ?: "${template.displayName} Catalog",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = PureWhite,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Text(
                                    text = if (sku != null) {
                                        "${NairaFormatter.format(sku.sellingPriceNaira)} / ${sku.retailUnitName}"
                                    } else {
                                        "$inStockCount items ready today"
                                    },
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = PureWhite
                                )
                                if (sku != null) {
                                    Text(
                                        text = "$sellableUnits left",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EmeraldContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Live Sync Protection Notice
            Surface(
                color = FieldCanvas,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, SubtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Sync,
                        contentDescription = null,
                        tint = SafetyAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Live Sync Protection: Shared links check live buffered stock & updated selling prices automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
            }

            // Caption Language Toggle + Copy Box
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CaptionLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = captionLang == lang,
                        onClick = { captionLang = lang },
                        label = { Text(lang.label) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("caption_lang_${lang.name.lowercase()}")
                    )
                }
            }

            Surface(
                color = FieldCanvas,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SubtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = captionText,
                        style = MaterialTheme.typography.bodySmall,
                        color = DeepSlateNavy
                    )
                    HorizontalDivider(color = SubtleBorder)
                    Text(
                        text = shopLink,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = SafetyAmber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 1-Tap Multi-Channel Share Buttons
            Button(
                onClick = {
                    ShareHelper.shareToSocialPlatform(context, "com.whatsapp", "WhatsApp", captionText)
                    onCopiedToast("Caption copied & opened WhatsApp share.")
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldVerified,
                    contentColor = PureWhite
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("share_whatsapp_status_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Share to WhatsApp / Status", style = MaterialTheme.typography.labelLarge)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        ShareHelper.shareToSocialPlatform(context, "com.facebook.katana", "Facebook", captionText)
                        onCopiedToast("Ready to post on Facebook.")
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("share_facebook_button")
                ) {
                    Text("Facebook", maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        ShareHelper.shareToSocialPlatform(context, "com.instagram.android", "Instagram", captionText)
                        onCopiedToast("Caption copied for Instagram Story / Post.")
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("share_instagram_button")
                ) {
                    Text("Instagram", maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        ShareHelper.shareToSocialPlatform(context, "com.twitter.android", "X", captionText)
                        onCopiedToast("Ready to post on X.")
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(0.7f)
                        .heightIn(min = 48.dp)
                        .testTag("share_x_button")
                ) {
                    Text("X", maxLines = 1)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        ShareHelper.copyToClipboard(context, "$captionText\n$shopLink")
                        onCopiedToast("Store link & caption copied!")
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("share_copy_link_button")
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy Link")
                }

                Button(
                    onClick = {
                        onDismiss()
                        onOpenBuyerShopPreview(sku?.id)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SafetyAmber,
                        contentColor = PureWhite
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .heightIn(min = 48.dp)
                        .testTag("share_open_buyer_shop_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Buyer Shop")
                }
            }
        }
    }
}
