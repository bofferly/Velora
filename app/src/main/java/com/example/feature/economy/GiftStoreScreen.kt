package com.example.feature.economy

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.common.VeloraConstants
import com.example.core.designsystem.EmptyStatePanel
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.RolePillBadge
import com.example.core.designsystem.VeloraBackdrop
import com.example.data.models.GiftCatalogItem
import com.example.ui.theme.VeloraAqua
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraRose
import com.example.ui.theme.VeloraViolet

@Composable
fun GiftStoreScreen(
    gifts: List<GiftCatalogItem>,
    onBack: () -> Unit
) {
    val categories = remember { listOf("All") + VeloraConstants.GIFT_CATEGORIES }
    var selectedCategory by remember { mutableStateOf("All") }
    var previewGift by remember { mutableStateOf<GiftCatalogItem?>(null) }

    val filteredGifts = remember(gifts, selectedCategory) {
        if (selectedCategory == "All") gifts
        else gifts.filter { it.category.equals(selectedCategory, ignoreCase = true) }
    }

    VeloraBackdrop {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Text(
                        stringResource(R.string.profile_gifts),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = VeloraGold)
                        Text(
                            text = stringResource(R.string.gift_server_guard),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }
            if (filteredGifts.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Rounded.CardGiftcard,
                        title = "No Gifts in $selectedCategory",
                        subtitle = "Administrators add, price, reorder, and activate virtual gifts in Admin → Economy → Gifts."
                    )
                }
            } else {
                items(filteredGifts.chunked(2), key = { row -> row.joinToString("_") { it.id } }) { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { gift ->
                            val tierColor = when (gift.animationTier.uppercase()) {
                                "LUXURY" -> VeloraGold
                                "PREMIUM" -> VeloraRose
                                else -> VeloraAqua
                            }
                            GlassCard(
                                modifier = Modifier.weight(1f),
                                goldBorder = gift.animationTier.equals("LUXURY", ignoreCase = true),
                                onClick = { previewGift = gift }
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(CircleShape)
                                            .background(Brush.radialGradient(listOf(tierColor.copy(alpha = 0.28f), VeloraViolet.copy(alpha = 0.08f)))),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (gift.imageUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = gift.imageUrl,
                                                contentDescription = gift.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize().clip(CircleShape)
                                            )
                                        } else {
                                            Icon(Icons.Rounded.CardGiftcard, contentDescription = stringResource(R.string.cd_gift_icon), tint = tierColor, modifier = Modifier.size(30.dp))
                                        }
                                    }
                                    Text(
                                        gift.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        RolePillBadge(gift.animationTier.ifBlank { "BASIC" }, accent = tierColor)
                                    }
                                    Text(
                                        "%,d coins".format(gift.coinPrice),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = VeloraGold
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }

    previewGift?.let { gift ->
        AlertDialog(
            onDismissRequest = { previewGift = null },
            title = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = VeloraGold)
                    Text(gift.name)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Category: ${gift.category} · Animation: ${gift.animationTier}")
                    Text("Cost: %,d coins".format(gift.coinPrice), color = VeloraGold, fontWeight = FontWeight.Bold)
                    if (gift.description.isNotBlank()) {
                        Text(gift.description, style = MaterialTheme.typography.bodySmall)
                    }
                    Text("Open any live voice room and tap the gift icon to send.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                TextButton(onClick = { previewGift = null }) { Text(stringResource(R.string.action_close)) }
            }
        )
    }
}
