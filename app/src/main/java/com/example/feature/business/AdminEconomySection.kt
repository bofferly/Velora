package com.example.feature.business

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.common.VeloraConstants
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.RolePillBadge
import com.example.core.designsystem.VeloraGradientButton
import com.example.data.models.CoinPackage
import com.example.data.models.GiftCatalogItem
import com.example.data.models.PromoCampaign
import com.example.data.models.PurchaseRecord
import com.example.data.models.SuspiciousActivityFlag
import com.example.data.models.VipPackage
import com.example.data.models.WalletTransaction
import com.example.ui.theme.VeloraAqua
import com.example.ui.theme.VeloraCrimson
import com.example.ui.theme.VeloraEmerald
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraRose
import com.example.ui.theme.VeloraViolet

@Composable
fun AdminEconomySection(
    isSuperAdmin: Boolean,
    coinPackages: List<CoinPackage>,
    gifts: List<GiftCatalogItem>,
    vipPackages: List<VipPackage>,
    purchases: List<PurchaseRecord>,
    allTransactions: List<WalletTransaction>,
    promoCampaigns: List<PromoCampaign>,
    suspiciousFlags: List<SuspiciousActivityFlag>,
    onSaveCoinPackage: (CoinPackage) -> Unit,
    onToggleCoinPackage: (String, Boolean) -> Unit,
    onSaveGift: (GiftCatalogItem) -> Unit,
    onToggleGift: (String, Boolean) -> Unit,
    onDeleteGift: (String) -> Unit,
    onSaveVipPackage: (VipPackage) -> Unit,
    onSavePromo: (PromoCampaign) -> Unit,
    onResolveFlag: (String, String) -> Unit,
    onAdjustWallet: (targetUid: String, amount: Long, reason: String, isCredit: Boolean) -> Unit,
    onTransferPromo: (targetUid: String, campaignId: String, amount: Long, reason: String) -> Unit,
    onReconcileWallet: (targetUid: String) -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) }
    val subTabs = listOf("Packages", "Gifts", "VIP", "Promos", "Purchases", "Ledger", "Flags", "Controls")

    var showPkgDialog by remember { mutableStateOf(false) }
    var editingPkg by remember { mutableStateOf<CoinPackage?>(null) }
    var showGiftDialog by remember { mutableStateOf(false) }
    var editingGift by remember { mutableStateOf<GiftCatalogItem?>(null) }
    var showVipDialog by remember { mutableStateOf(false) }
    var showPromoDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            subTabs.forEachIndexed { idx, label ->
                FilterChip(selected = subTab == idx, onClick = { subTab = idx }, label = { Text(label) })
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (subTab) {
                0 -> { // Coin Packages
                    item {
                        VeloraGradientButton(
                            text = "Add Coin Package",
                            icon = Icons.Rounded.Add,
                            onClick = { editingPkg = null; showPkgDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    items(coinPackages, key = { it.id }) { pkg ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pkg.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                                    Text("%,d + %,d bonus · %s".format(pkg.coins, pkg.bonusCoins, pkg.playProductId.ifBlank { "no SKU" }), style = MaterialTheme.typography.labelSmall, color = VeloraGold)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(onClick = { editingPkg = pkg; showPkgDialog = true }) { Text("Edit") }
                                    Switch(checked = pkg.active, onCheckedChange = { onToggleCoinPackage(pkg.id, it) })
                                }
                            }
                        }
                    }
                }
                1 -> { // Gifts
                    item {
                        VeloraGradientButton(
                            text = "Add Virtual Gift",
                            icon = Icons.Rounded.Add,
                            onClick = { editingGift = null; showGiftDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    items(gifts, key = { it.id }) { g ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${g.name} (#${g.sortOrder})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                                    Text("${g.category} · ${g.animationTier} · %,d coins".format(g.coinPrice), style = MaterialTheme.typography.labelSmall, color = VeloraRose)
                                }
                                TextButton(onClick = { editingGift = g; showGiftDialog = true }) { Text("Edit") }
                                Switch(checked = g.active, onCheckedChange = { onToggleGift(g.id, it) })
                                IconButton(onClick = { onDeleteGift(g.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete gift", tint = VeloraCrimson)
                                }
                            }
                        }
                    }
                }
                2 -> { // VIP
                    item {
                        VeloraGradientButton(
                            text = "Add VIP Tier",
                            icon = Icons.Rounded.Add,
                            onClick = { showVipDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    items(vipPackages, key = { it.id }) { v ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("${v.title} (${v.tier})", style = MaterialTheme.typography.titleSmall, color = VeloraGold)
                                Text("${v.durationDays}d · %,d coins · SKU: %s".format(v.coinPrice, v.playProductId.ifBlank { "—" }), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                3 -> { // Promos
                    item {
                        VeloraGradientButton(
                            text = "New Promo Campaign",
                            icon = Icons.Rounded.Add,
                            onClick = { showPromoDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    items(promoCampaigns, key = { it.id }) { c ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(c.title, style = MaterialTheme.typography.titleSmall, color = VeloraAqua)
                                    Text("+%,d bonus · %d/%d claims".format(c.bonusCoins, c.claimedCount, c.maxClaims), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                RolePillBadge(if (c.active) "ACTIVE" else "PAUSED", accent = if (c.active) VeloraEmerald else VeloraCrimson)
                            }
                        }
                    }
                }
                4 -> items(purchases.take(40), key = { it.id }) { p ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${p.productType} · ${p.productId.ifBlank { p.packageId }}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text("User: ${p.userId.take(10)}… · ${p.status}", style = MaterialTheme.typography.labelSmall, color = if (p.status == "VERIFIED") VeloraEmerald else VeloraGold)
                            }
                            Text("+%,d".format(p.coinsCredited), style = MaterialTheme.typography.labelLarge, color = VeloraGold)
                        }
                    }
                }
                5 -> if (!isSuperAdmin) {
                    item { SuperAdminGateCard() }
                } else {
                    items(allTransactions.take(40), key = { it.id }) { tx ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${tx.type} (${tx.userId.take(8)}…)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                                    Text("Bal: %,d → %,d · %s".format(tx.previousBalance, tx.newBalance, tx.currency), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text((if (tx.amount >= 0) "+" else "") + "%,d".format(tx.amount), color = if (tx.amount >= 0) VeloraEmerald else VeloraCrimson)
                            }
                        }
                    }
                }
                6 -> if (!isSuperAdmin) {
                    item { SuperAdminGateCard() }
                } else {
                    items(suspiciousFlags, key = { it.id }) { flag ->
                        GlassCard(modifier = Modifier.fillMaxWidth(), goldBorder = flag.severity == "CRITICAL") {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${flag.category} · ${flag.severity}", style = MaterialTheme.typography.labelLarge, color = VeloraCrimson)
                                    Text(flag.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (flag.status == "OPEN") {
                                    IconButton(onClick = { onResolveFlag(flag.id, "RESOLVED") }) {
                                        Icon(Icons.Rounded.Check, contentDescription = "Resolve flag", tint = VeloraEmerald)
                                    }
                                }
                            }
                        }
                    }
                }
                else -> item {
                    if (!isSuperAdmin) {
                        SuperAdminGateCard()
                    } else {
                        SuperAdminControlsCard(
                            onAdjustWallet = onAdjustWallet,
                            onTransferPromo = onTransferPromo,
                            onReconcileWallet = onReconcileWallet
                        )
                    }
                }
            }
        }
    }

    if (showPkgDialog) {
        CoinPackageEditorDialog(
            initial = editingPkg,
            onSave = { onSaveCoinPackage(it); showPkgDialog = false },
            onDismiss = { showPkgDialog = false }
        )
    }
    if (showGiftDialog) {
        GiftEditorDialog(
            initial = editingGift,
            onSave = { onSaveGift(it); showGiftDialog = false },
            onDismiss = { showGiftDialog = false }
        )
    }
    if (showVipDialog) {
        VipEditorDialog(
            onSave = { onSaveVipPackage(it); showVipDialog = false },
            onDismiss = { showVipDialog = false }
        )
    }
    if (showPromoDialog) {
        PromoEditorDialog(
            onSave = { onSavePromo(it); showPromoDialog = false },
            onDismiss = { showPromoDialog = false }
        )
    }
}

@Composable
private fun SuperAdminGateCard() {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = VeloraCrimson)
            Text("Sensitive financial controls require Super Administrator access.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SuperAdminControlsCard(
    onAdjustWallet: (String, Long, String, Boolean) -> Unit,
    onTransferPromo: (String, String, Long, String) -> Unit,
    onReconcileWallet: (String) -> Unit
) {
    var uid by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("1000") }
    var reason by remember { mutableStateOf("") }
    var campaignId by remember { mutableStateOf("") }

    GlassCard(modifier = Modifier.fillMaxWidth(), goldBorder = true) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Super Admin Financial Controls", style = MaterialTheme.typography.titleMedium, color = VeloraGold)
            OutlinedTextField(value = uid, onValueChange = { uid = it.trim() }, label = { Text("Target User UID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = amount, onValueChange = { amount = it.filter(Char::isDigit) }, label = { Text("Coin Amount") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = reason, onValueChange = { reason = it.take(120) }, label = { Text("Audit Reason") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = campaignId, onValueChange = { campaignId = it.trim() }, label = { Text("Campaign ID (for promo)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                TextButton(enabled = uid.isNotBlank() && (amount.toLongOrNull() ?: 0L) > 0, onClick = {
                    onAdjustWallet(uid, amount.toLong(), reason.ifBlank { "Super admin credit" }, true)
                }) { Text("Credit", color = VeloraEmerald) }
                TextButton(enabled = uid.isNotBlank() && (amount.toLongOrNull() ?: 0L) > 0, onClick = {
                    onAdjustWallet(uid, amount.toLong(), reason.ifBlank { "Super admin debit" }, false)
                }) { Text("Debit", color = VeloraCrimson) }
                TextButton(enabled = uid.isNotBlank() && (amount.toLongOrNull() ?: 0L) > 0, onClick = {
                    onTransferPromo(uid, campaignId, amount.toLong(), reason.ifBlank { "Promo bonus" })
                }) { Text("Promo", color = VeloraAqua) }
                TextButton(enabled = uid.isNotBlank(), onClick = { onReconcileWallet(uid) }) {
                    Text("Audit", color = VeloraViolet)
                }
            }
        }
    }
}

@Composable
private fun CoinPackageEditorDialog(initial: CoinPackage?, onSave: (CoinPackage) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var coins by remember { mutableStateOf((initial?.coins ?: 1000L).toString()) }
    var bonus by remember { mutableStateOf((initial?.bonusCoins ?: 0L).toString()) }
    var sku by remember { mutableStateOf(initial?.playProductId ?: "") }
    var priceLabel by remember { mutableStateOf(initial?.priceLabel ?: "") }
    var badge by remember { mutableStateOf(initial?.badge ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New Coin Package" else "Edit Coin Package") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                OutlinedTextField(value = coins, onValueChange = { coins = it.filter(Char::isDigit) }, label = { Text("Coins") }, singleLine = true)
                OutlinedTextField(value = bonus, onValueChange = { bonus = it.filter(Char::isDigit) }, label = { Text("Bonus Coins") }, singleLine = true)
                OutlinedTextField(value = sku, onValueChange = { sku = it.trim() }, label = { Text("Google Play Product ID") }, singleLine = true)
                OutlinedTextField(value = priceLabel, onValueChange = { priceLabel = it }, label = { Text("Fallback Price Label") }, singleLine = true)
                OutlinedTextField(value = badge, onValueChange = { badge = it }, label = { Text("Promo Badge (optional)") }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank() && (coins.toLongOrNull() ?: 0L) > 0, onClick = {
                onSave(
                    CoinPackage(
                        id = initial?.id.orEmpty(),
                        name = name,
                        coins = coins.toLongOrNull() ?: 1000L,
                        bonusCoins = bonus.toLongOrNull() ?: 0L,
                        playProductId = sku,
                        priceLabel = priceLabel,
                        badge = badge,
                        promotional = badge.isNotBlank(),
                        active = initial?.active ?: true
                    )
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun GiftEditorDialog(initial: GiftCatalogItem?, onSave: (GiftCatalogItem) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var desc by remember { mutableStateOf(initial?.description ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "Basic") }
    var price by remember { mutableStateOf((initial?.coinPrice ?: 50L).toString()) }
    var tier by remember { mutableStateOf(initial?.animationTier ?: "BASIC") }
    var order by remember { mutableStateOf((initial?.sortOrder ?: 0L).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New Virtual Gift" else "Edit Gift") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Gift Name") }, singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, maxLines = 2)
                OutlinedTextField(value = price, onValueChange = { price = it.filter(Char::isDigit) }, label = { Text("Coin Price") }, singleLine = true)
                OutlinedTextField(value = order, onValueChange = { order = it.filter(Char::isDigit) }, label = { Text("Sort Order") }, singleLine = true)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    VeloraConstants.GIFT_CATEGORIES.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    VeloraConstants.ANIMATION_TIERS.forEach { t ->
                        FilterChip(selected = tier == t, onClick = { tier = t }, label = { Text(t) })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank() && (price.toLongOrNull() ?: 0L) > 0, onClick = {
                onSave(
                    GiftCatalogItem(
                        id = initial?.id.orEmpty(),
                        name = name,
                        description = desc,
                        category = category,
                        coinPrice = price.toLongOrNull() ?: 50L,
                        animationTier = tier,
                        sortOrder = order.toLongOrNull() ?: 0L,
                        active = initial?.active ?: true
                    )
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun VipEditorDialog(onSave: (VipPackage) -> Unit, onDismiss: () -> Unit) {
    var title by remember { mutableStateOf("") }
    var tier by remember { mutableStateOf("SILVER") }
    var days by remember { mutableStateOf("30") }
    var coins by remember { mutableStateOf("499") }
    var sku by remember { mutableStateOf("") }
    var perks by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New VIP Package") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("SILVER", "GOLD", "ROYAL", "IMPERIAL").forEach { t ->
                        FilterChip(selected = tier == t, onClick = { tier = t }, label = { Text(t) })
                    }
                }
                OutlinedTextField(value = days, onValueChange = { days = it.filter(Char::isDigit) }, label = { Text("Duration Days") }, singleLine = true)
                OutlinedTextField(value = coins, onValueChange = { coins = it.filter(Char::isDigit) }, label = { Text("Coin Price (optional)") }, singleLine = true)
                OutlinedTextField(value = sku, onValueChange = { sku = it.trim() }, label = { Text("Play Subscription SKU") }, singleLine = true)
                OutlinedTextField(value = perks, onValueChange = { perks = it }, label = { Text("Perks") }, maxLines = 2)
            }
        },
        confirmButton = {
            TextButton(enabled = title.isNotBlank(), onClick = {
                onSave(VipPackage(tier = tier, title = title, durationDays = days.toLongOrNull() ?: 30L, coinPrice = coins.toLongOrNull() ?: 0L, playProductId = sku, perks = perks, active = true))
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun PromoEditorDialog(onSave: (PromoCampaign) -> Unit, onDismiss: () -> Unit) {
    var title by remember { mutableStateOf("") }
    var bonus by remember { mutableStateOf("250") }
    var maxClaims by remember { mutableStateOf("100") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Promo Campaign") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Campaign Title") }, singleLine = true)
                OutlinedTextField(value = bonus, onValueChange = { bonus = it.filter(Char::isDigit) }, label = { Text("Bonus Coins") }, singleLine = true)
                OutlinedTextField(value = maxClaims, onValueChange = { maxClaims = it.filter(Char::isDigit) }, label = { Text("Max Claims") }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(enabled = title.isNotBlank(), onClick = {
                onSave(PromoCampaign(title = title, bonusCoins = bonus.toLongOrNull() ?: 250L, maxClaims = maxClaims.toLongOrNull() ?: 100L, active = true))
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
