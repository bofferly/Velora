package com.example.feature.economy

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.android.billingclient.api.ProductDetails
import com.example.R
import com.example.core.billing.BillingConnectionState
import com.example.core.common.EconomyStats
import com.example.core.designsystem.EmptyStatePanel
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.RolePillBadge
import com.example.core.designsystem.VeloraBackdrop
import com.example.core.designsystem.VeloraGradientButton
import com.example.data.models.CoinPackage
import com.example.data.models.GiftTransaction
import com.example.data.models.PurchaseRecord
import com.example.data.models.Wallet
import com.example.data.models.WalletTransaction
import com.example.ui.theme.VeloraAqua
import com.example.ui.theme.VeloraCrimson
import com.example.ui.theme.VeloraEmerald
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraObsidian
import com.example.ui.theme.VeloraRose
import com.example.ui.theme.VeloraViolet
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatDate(date: Date?): String {
    if (date == null) return ""
    return SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(date)
}

@Composable
fun WalletScreen(
    wallet: Wallet?,
    coinPackages: List<CoinPackage>,
    transactions: List<WalletTransaction>,
    purchases: List<PurchaseRecord>,
    giftsSent: List<GiftTransaction>,
    economyStats: EconomyStats,
    billingState: BillingConnectionState,
    billingStatusMessage: String?,
    productDetailsMap: Map<String, ProductDetails>,
    onPurchasePackage: (CoinPackage) -> Unit,
    onRestorePurchases: () -> Unit,
    onBack: () -> Unit
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var historyTab by remember { mutableIntStateOf(0) }

    val filteredTx = remember(transactions, historyTab) {
        when (historyTab) {
            1 -> transactions.filter { it.type.contains("PURCHASE") || it.type.contains("PROMO") || it.type.contains("DAILY") }
            2 -> transactions.filter { it.type.contains("GIFT") }
            else -> transactions
        }
    }

    VeloraBackdrop {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("wallet_back_button")) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.action_back),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Text(
                            stringResource(R.string.profile_wallet),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    OutlinedButton(
                        onClick = onRestorePurchases,
                        modifier = Modifier.testTag("wallet_restore_button"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = VeloraGold)
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Restore", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            // Hero Coin Vault Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .border(
                            1.dp,
                            Brush.horizontalGradient(listOf(VeloraGold.copy(alpha = 0.7f), VeloraViolet.copy(alpha = 0.45f))),
                            RoundedCornerShape(24.dp)
                        )
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_wallet_vault_coins_1797803352417),
                        contentDescription = stringResource(R.string.cd_wallet_banner),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(VeloraObsidian.copy(alpha = 0.90f), VeloraObsidian.copy(alpha = 0.25f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = VeloraGold, modifier = Modifier.size(16.dp))
                                Text("AVAILABLE BALANCE", style = MaterialTheme.typography.labelSmall, color = VeloraGold)
                            }
                            Text(
                                text = "%,d Coins".format(wallet?.coinBalance ?: 0L),
                                style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = "Promo Bonus: %,d coins".format(wallet?.bonusBalance ?: 0L),
                                style = MaterialTheme.typography.labelMedium,
                                color = VeloraAqua
                            )
                        }
                        VeloraGradientButton(
                            text = stringResource(R.string.wallet_recharge),
                            icon = Icons.Rounded.MonetizationOn,
                            onClick = { scope.launch { listState.animateScrollToItem(4) } },
                            modifier = Modifier.testTag("wallet_recharge_cta")
                        )
                    }
                }
            }

            // Wallet Telemetry Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        WalletStatTile("Purchased", "%,d".format(wallet?.totalPurchased ?: 0L), VeloraEmerald, Modifier.weight(1f))
                        WalletStatTile("Received", "%,d".format(wallet?.totalReceived ?: 0L), VeloraAqua, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        WalletStatTile("Total Spent", "%,d".format(wallet?.totalSpent ?: 0L), VeloraRose, Modifier.weight(1f))
                        WalletStatTile("Gift Spend (Mo)", "%,d".format(economyStats.monthlyCoinsSpent), VeloraGold, Modifier.weight(1f))
                    }
                }
            }

            // Server Verification & Billing Status Notice
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = VeloraAqua, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Google Play Billing: ${billingState.name}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (billingState == BillingConnectionState.CONNECTED) VeloraEmerald else VeloraGold
                            )
                        }
                        Text(
                            text = billingStatusMessage ?: stringResource(R.string.wallet_server_guard),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Coin Packages
            item {
                Text("Coin Packages", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
            }
            if (coinPackages.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Rounded.MonetizationOn,
                        title = "Packages Published by Admin",
                        subtitle = "Active Google Play coin bundles configured in Admin → Economy appear here with live Play Store pricing."
                    )
                }
            } else {
                items(coinPackages.chunked(2), key = { row -> row.joinToString("_") { it.id } }) { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { pkg ->
                            val livePrice = productDetailsMap[pkg.playProductId]
                                ?.oneTimePurchaseOfferDetails
                                ?.formattedPrice
                            GlassCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("coin_pkg_${pkg.id}"),
                                goldBorder = pkg.promotional || pkg.badge.isNotBlank(),
                                onClick = { onPurchasePackage(pkg) }
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            pkg.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (pkg.badge.isNotBlank()) {
                                            RolePillBadge(pkg.badge, accent = VeloraRose)
                                        }
                                    }
                                    Text(
                                        "%,d Coins".format(pkg.coins),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = VeloraGold
                                    )
                                    if (pkg.bonusCoins > 0L) {
                                        Text(
                                            "+ %,d bonus coins".format(pkg.bonusCoins),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = VeloraEmerald
                                        )
                                    }
                                    RolePillBadge(
                                        label = livePrice ?: pkg.priceLabel.ifBlank { "Configure in Play" },
                                        accent = if (livePrice != null) VeloraEmerald else VeloraViolet
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            // Recent Verified Purchases summary
            if (purchases.isNotEmpty()) {
                item {
                    Text("Play Store Purchase Records", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                }
                items(purchases.take(5), key = { "pur_${it.id}" }) { rec ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rec.productId.ifBlank { rec.packageId }, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    "${rec.status} · ${formatDate(rec.createdAt?.toDate())}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (rec.status == "VERIFIED") VeloraEmerald else VeloraGold
                                )
                            }
                            Text("+%,d".format(rec.coinsCredited), style = MaterialTheme.typography.labelLarge, color = VeloraGold)
                        }
                    }
                }
            }

            // Ledger & Gift Spending Tabs
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ledger & Gift History", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
                    TabRow(selectedTabIndex = historyTab, containerColor = Color.Transparent, contentColor = VeloraGold) {
                        Tab(selected = historyTab == 0, onClick = { historyTab = 0 }, text = { Text("All (${transactions.size})") })
                        Tab(selected = historyTab == 1, onClick = { historyTab = 1 }, text = { Text("Top-ups") })
                        Tab(selected = historyTab == 2, onClick = { historyTab = 2 }, text = { Text("Gifts (${giftsSent.size})") })
                    }
                }
            }

            if (filteredTx.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = VeloraGold)
                            Text(
                                "No immutable transactions recorded in this filter yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filteredTx, key = { it.id }) { tx ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    tx.description.ifBlank { tx.type },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${tx.status} · Bal: %,d → %,d · %s".format(tx.previousBalance, tx.newBalance, formatDate(tx.createdAt?.toDate())),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = (if (tx.amount >= 0) "+" else "") + "%,d".format(tx.amount),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (tx.amount >= 0) VeloraEmerald else VeloraCrimson
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun WalletStatTile(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier, contentPadding = PaddingValues(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = accent)
        }
    }
}
