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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.android.billingclient.api.ProductDetails
import com.example.R
import com.example.core.common.EconomyMath
import com.example.core.common.VipTier
import com.example.core.designsystem.EmptyStatePanel
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.RolePillBadge
import com.example.core.designsystem.VeloraBackdrop
import com.example.core.designsystem.VeloraGradientButton
import com.example.data.models.AchievementRecord
import com.example.data.models.LevelConfig
import com.example.data.models.UserProfile
import com.example.data.models.VipHistoryEntry
import com.example.data.models.VipMembership
import com.example.data.models.VipPackage
import com.example.ui.theme.VeloraAqua
import com.example.ui.theme.VeloraEmerald
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraObsidian
import com.example.ui.theme.VeloraRose
import com.example.ui.theme.VeloraViolet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun fmtDate(date: Date?): String {
    if (date == null) return "—"
    return SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(date)
}

@Composable
fun VipScreen(
    currentTier: String,
    membership: VipMembership?,
    vipPackages: List<VipPackage>,
    vipHistory: List<VipHistoryEntry>,
    productDetailsMap: Map<String, ProductDetails>,
    onSubscribePlay: (VipPackage) -> Unit,
    onRedeemWithCoins: (VipPackage) -> Unit,
    onBack: () -> Unit
) {
    VeloraBackdrop {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Text(stringResource(R.string.profile_vip), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                }
            }

            // Luxury VIP Crown Hero Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .border(1.dp, VeloraGold.copy(alpha = 0.65f), RoundedCornerShape(24.dp))
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_vip_crown_crest_1797803363453),
                        contentDescription = stringResource(R.string.cd_vip_banner),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.horizontalGradient(listOf(VeloraObsidian.copy(alpha = 0.90f), VeloraObsidian.copy(alpha = 0.2f))))
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            RolePillBadge("CURRENT MEMBERSHIP", accent = VeloraGold)
                            Text(
                                VipTier.safeParse(currentTier).label,
                                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                        if (membership != null && membership.status == "ACTIVE") {
                            Text(
                                "Active: ${fmtDate(membership.startedAt?.toDate())} → Expires ${fmtDate(membership.expiresAt?.toDate())}",
                                style = MaterialTheme.typography.labelMedium,
                                color = VeloraEmerald
                            )
                        } else {
                            Text(
                                "Unlock royal frames, entrance effects & exclusive gifts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }

            item {
                Text("Available VIP Tiers", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
            }

            if (vipPackages.isNotEmpty()) {
                items(vipPackages, key = { it.id }) { pkg ->
                    val subPrice = productDetailsMap[pkg.playProductId]
                        ?.subscriptionOfferDetails
                        ?.firstOrNull()
                        ?.pricingPhases
                        ?.pricingPhaseList
                        ?.firstOrNull()
                        ?.formattedPrice
                    GlassCard(modifier = Modifier.fillMaxWidth(), goldBorder = pkg.tier in listOf("ROYAL", "IMPERIAL")) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = VeloraGold)
                                    Text(pkg.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = VeloraGold)
                                }
                                RolePillBadge("${pkg.durationDays} days", accent = VeloraViolet)
                            }
                            Text(pkg.perks, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Frame: ${pkg.frameKey} · Entry: ${pkg.entryEffectKey} · Theme: ${pkg.themeKey}", style = MaterialTheme.typography.labelSmall, color = VeloraAqua)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                if (pkg.playProductId.isNotBlank()) {
                                    VeloraGradientButton(
                                        text = subPrice ?: "Subscribe (Play)",
                                        onClick = { onSubscribePlay(pkg) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pkg.coinPrice > 0L) {
                                    VeloraGradientButton(
                                        text = "%,d Coins".format(pkg.coinPrice),
                                        onClick = { onRedeemWithCoins(pkg) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                items(VipTier.entries.filter { it != VipTier.NONE }) { tier ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = VeloraGold, modifier = Modifier.size(18.dp))
                                    Text(tier.label, style = MaterialTheme.typography.titleMedium, color = VeloraGold)
                                }
                                Text(tier.perkSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(tier.monthlyLabel, style = MaterialTheme.typography.labelSmall, color = VeloraRose)
                        }
                    }
                }
            }

            if (vipHistory.isNotEmpty()) {
                item { Text("Membership History", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground) }
                items(vipHistory, key = { it.id }) { entry ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("${entry.tier} · ${entry.action}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text("${entry.source} · ${fmtDate(entry.createdAt?.toDate())}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (entry.coinCost > 0L) {
                                Text("-%,d".format(entry.coinCost), style = MaterialTheme.typography.labelLarge, color = VeloraRose)
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
fun LevelsScreen(
    profile: UserProfile?,
    levelConfigs: List<LevelConfig>,
    achievements: List<AchievementRecord>,
    onBack: () -> Unit
) {
    val progress = EconomyMath.computeLevelProgress(profile?.xp ?: 0L, levelConfigs)

    VeloraBackdrop {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Text(stringResource(R.string.profile_levels), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), goldBorder = true) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.MilitaryTech, contentDescription = null, tint = VeloraGold, modifier = Modifier.size(30.dp))
                                Column {
                                    Text("Level ${progress.level}", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                                    Text(progress.badgeTitle, style = MaterialTheme.typography.labelMedium, color = VeloraGold)
                                }
                            }
                            RolePillBadge("%,d XP".format(progress.currentXp), accent = VeloraAqua)
                        }
                        LinearProgressIndicator(
                            progress = { progress.progressFraction },
                            modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)),
                            color = VeloraGold,
                            trackColor = Color.White.copy(alpha = 0.14f)
                        )
                        Text(
                            "Next level at %,d XP (calculated strictly server-side from verified activity)".format(progress.nextLevelXp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { Text("Achievements (${achievements.size})", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground) }
            if (achievements.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Rounded.EmojiEvents,
                        title = "No Achievements Unlocked Yet",
                        subtitle = "Send or receive gifts, claim daily missions, and host live rooms to earn server-verified badges and XP."
                    )
                }
            } else {
                items(achievements, key = { it.id }) { ach ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ach.title, style = MaterialTheme.typography.titleMedium, color = VeloraGold)
                                Text(ach.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            RolePillBadge("+${ach.xpReward} XP", accent = VeloraEmerald)
                        }
                    }
                }
            }

            if (levelConfigs.isNotEmpty()) {
                item { Text("Configured Level Milestones", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground) }
                items(levelConfigs, key = { it.id }) { cfg ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Lv.${cfg.level} · ${cfg.badgeTitle}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                if (cfg.perkSummary.isNotBlank()) Text(cfg.perkSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("%,d XP".format(cfg.requiredXp), style = MaterialTheme.typography.labelLarge, color = VeloraAqua)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
