package com.example.feature.home

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.LiveBadge
import com.example.core.designsystem.RolePillBadge
import com.example.core.designsystem.VeloraAvatar
import com.example.core.designsystem.VerifiedHostBadge
import com.example.core.designsystem.roomCoverDrawableRes
import com.example.data.models.DailyTask
import com.example.data.models.LiveRoom
import com.example.data.models.UserProfile
import com.example.ui.theme.VeloraAqua
import com.example.ui.theme.VeloraEmerald
import com.example.ui.theme.VeloraGlassFillStrong
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraGoldSoft
import com.example.ui.theme.VeloraObsidian
import com.example.ui.theme.VeloraRose
import com.example.ui.theme.VeloraRoseSoft
import com.example.ui.theme.VeloraViolet
import java.text.NumberFormat
import java.util.Locale

internal fun formatCoinAmount(amount: Long): String {
    return if (amount >= 100_000L) {
        String.format(Locale.US, "%.1fK", amount / 1_000.0)
    } else {
        NumberFormat.getIntegerInstance(Locale.US).format(amount)
    }
}

internal fun formatCompactCount(count: Long): String {
    return when {
        count >= 1_000_000L -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
        count >= 1_000L -> String.format(Locale.US, "%.1fK", count / 1_000.0)
        else -> count.toString()
    }
}

internal fun categoryIcon(category: String): ImageVector = when (category.lowercase(Locale.ROOT)) {
    "music" -> Icons.Rounded.MusicNote
    "lounge" -> Icons.Rounded.Weekend
    "talk" -> Icons.Rounded.Forum
    "gaming" -> Icons.Rounded.SportsEsports
    "karaoke" -> Icons.Rounded.Mic
    "poetry" -> Icons.Rounded.AutoStories
    "party" -> Icons.Rounded.Celebration
    else -> Icons.Rounded.GraphicEq
}

@Composable
internal fun CoinBalancePill(
    coinBalance: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background == VeloraObsidian
    val pillTextColor = if (isDark) VeloraGoldSoft else MaterialTheme.colorScheme.tertiary
    val pillFill = if (isDark) {
        Brush.horizontalGradient(
            listOf(
                VeloraGold.copy(alpha = 0.22f),
                VeloraRose.copy(alpha = 0.14f)
            )
        )
    } else {
        Brush.horizontalGradient(
            listOf(
                VeloraGold.copy(alpha = 0.28f),
                VeloraRose.copy(alpha = 0.16f)
            )
        )
    }

    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .background(pillFill)
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    listOf(VeloraGold.copy(alpha = 0.72f), VeloraRose.copy(alpha = 0.42f))
                ),
                shape = RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .testTag("home_coin_button")
            .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.MonetizationOn,
            contentDescription = stringResource(R.string.profile_wallet),
            tint = pillTextColor,
            modifier = Modifier.size(17.dp)
        )
        Text(
            text = formatCoinAmount(coinBalance),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = pillTextColor,
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(VeloraGold),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.cd_add_coins),
                tint = VeloraObsidian,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
internal fun SoundwaveEqualizer(
    modifier: Modifier = Modifier,
    color: Color = VeloraGold
) {
    val infinite = rememberInfiniteTransition(label = "eq")
    val phaseA by infinite.animateFloat(
        initialValue = 0.28f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
        label = "eq_a"
    )
    val phaseB by infinite.animateFloat(
        initialValue = 0.95f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(510, easing = LinearEasing), RepeatMode.Reverse),
        label = "eq_b"
    )
    val phaseC by infinite.animateFloat(
        initialValue = 0.42f,
        targetValue = 0.96f,
        animationSpec = infiniteRepeatable(tween(360, easing = LinearEasing), RepeatMode.Reverse),
        label = "eq_c"
    )
    val heights = listOf(phaseA, phaseB, phaseC, phaseA * 0.8f)

    Canvas(modifier = modifier.size(width = 18.dp, height = 13.dp)) {
        val barWidth = size.width / 6.5f
        val gap = (size.width - barWidth * heights.size) / (heights.size - 1)
        heights.forEachIndexed { index, factor ->
            val barHeight = (size.height * factor).coerceAtLeast(3.dp.toPx())
            val x = index * (barWidth + gap)
            val y = size.height - barHeight
            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
internal fun HomeVaultTelemetryRow(
    coinBalance: Long,
    bonusBalance: Long,
    liveRoomsCount: Int,
    creatorsCount: Int,
    onOpenWallet: () -> Unit,
    onOpenLive: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        GlassCard(
            modifier = Modifier
                .weight(1.35f)
                .minimumInteractiveComponentSize()
                .testTag("home_vault_card"),
            shape = RoundedCornerShape(18.dp),
            goldBorder = true,
            onClick = onOpenWallet,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.home_coin_balance),
                        style = MaterialTheme.typography.labelSmall,
                        color = VeloraGold
                    )
                    Text(
                        text = formatCoinAmount(coinBalance),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
                if (bonusBalance > 0L) {
                    RolePillBadge(
                        label = "+${formatCompactCount(bonusBalance)} ${stringResource(R.string.home_bonus_balance)}",
                        accent = VeloraRose
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(VeloraGold.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MonetizationOn,
                            contentDescription = stringResource(R.string.profile_wallet),
                            tint = VeloraGold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        GlassCard(
            modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize(),
            shape = RoundedCornerShape(18.dp),
            onClick = onOpenLive,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.home_live_now),
                        style = MaterialTheme.typography.labelSmall,
                        color = VeloraRoseSoft
                    )
                    Text(
                        text = "$liveRoomsCount",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.home_hosts_online),
                        style = MaterialTheme.typography.labelSmall,
                        color = VeloraAqua
                    )
                    Text(
                        text = "$creatorsCount",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
internal fun DailyRewardsBanner(
    dailyTasks: List<DailyTask>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTasks = dailyTasks.filter { it.active }
    val totalRewardCoins = activeTasks.sumOf { it.rewardCoins }
    val title = if (activeTasks.isNotEmpty()) {
        "Up to ${formatCoinAmount(totalRewardCoins)} Coins"
    } else {
        stringResource(R.string.home_daily_rewards_empty_title)
    }
    val subtitle = if (activeTasks.isNotEmpty()) {
        val countLabel = if (activeTasks.size == 1) "1 mission" else "${activeTasks.size} missions"
        "$countLabel available · ${activeTasks.first().title}"
    } else {
        stringResource(R.string.home_daily_rewards_empty_subtitle)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(162.dp)
            .clip(RoundedCornerShape(24.dp))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        VeloraGold.copy(alpha = 0.68f),
                        VeloraRose.copy(alpha = 0.48f),
                        VeloraViolet.copy(alpha = 0.35f)
                    )
                ),
                shape = RoundedCornerShape(24.dp)
            )
            .clickable(onClick = onClick)
            .testTag("home_daily_rewards_banner")
    ) {
        Image(
            painter = painterResource(R.drawable.img_daily_rewards_banner_1797802267396),
            contentDescription = stringResource(R.string.cd_daily_rewards_banner),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to VeloraObsidian.copy(alpha = 0.90f),
                        0.56f to VeloraObsidian.copy(alpha = 0.62f),
                        1.0f to Color.Transparent
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(0.70f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(VeloraGold.copy(alpha = 0.18f))
                        .border(1.dp, VeloraGold.copy(alpha = 0.5f), RoundedCornerShape(50))
                        .padding(horizontal = 9.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = VeloraGold,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = stringResource(R.string.home_daily_rewards_eyebrow),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = VeloraGoldSoft
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.80f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(listOf(VeloraGold, VeloraRose))
                    )
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = stringResource(R.string.home_daily_rewards_cta),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = VeloraObsidian
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = VeloraObsidian,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
fun FeaturedRoomCard(
    room: LiveRoom,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSpotlight: Boolean = false
) {
    val borderBrush = if (isSpotlight) {
        Brush.linearGradient(
            listOf(VeloraGold.copy(alpha = 0.82f), VeloraRose.copy(alpha = 0.55f), VeloraViolet.copy(alpha = 0.35f))
        )
    } else {
        Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.24f), VeloraViolet.copy(alpha = 0.18f))
        )
    }

    Box(
        modifier = modifier
            .width(268.dp)
            .height(198.dp)
            .clip(RoundedCornerShape(24.dp))
            .border(1.dp, borderBrush, RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .testTag("home_featured_room_${room.id}")
    ) {
        Image(
            painter = painterResource(roomCoverDrawableRes(room.coverKey)),
            contentDescription = stringResource(R.string.cd_room_cover),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.38f),
                        0.48f to VeloraObsidian.copy(alpha = 0.28f),
                        1.0f to VeloraObsidian.copy(alpha = 0.94f)
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LiveBadge()
                    SoundwaveEqualizer(color = VeloraGold)
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(VeloraObsidian.copy(alpha = 0.65f))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(50))
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Headphones,
                        contentDescription = null,
                        tint = VeloraGold,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = formatCompactCount(room.participantCount),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(VeloraGlassFillStrong.copy(alpha = 0.84f))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = room.category.uppercase(Locale.ROOT),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = VeloraGold,
                        maxLines = 1
                    )
                    Text(
                        text = "${room.seatCount} seats",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
                Text(
                    text = room.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        VeloraAvatar(
                            imageUrl = room.hostAvatarUrl,
                            displayName = room.hostName,
                            size = 26.dp,
                            ringColors = listOf(VeloraGold, VeloraRose)
                        )
                        Text(
                            text = room.hostName,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.86f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(VeloraGold.copy(alpha = 0.22f))
                            .border(1.dp, VeloraGold.copy(alpha = 0.55f), RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.home_join_stage),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = VeloraGoldSoft
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = VeloraGoldSoft,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PopularHostCard(
    member: UserProfile,
    rank: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rankAccent = when (rank) {
        1 -> VeloraGold
        2 -> Color(0xFFD8D6EC)
        3 -> VeloraRoseSoft
        else -> VeloraViolet
    }
    val isLive = member.onlineStatus.equals("live", ignoreCase = true)
    val isOnline = isLive || member.onlineStatus.equals("online", ignoreCase = true)
    val metricLabel = if (member.followersCount > 0L) {
        "${formatCompactCount(member.followersCount)} followers"
    } else if (member.giftsReceivedCount > 0L) {
        "${formatCompactCount(member.giftsReceivedCount)} gifts"
    } else {
        "Lv.${member.level} · ${member.country}"
    }

    GlassCard(
        modifier = modifier
            .width(152.dp)
            .testTag("home_host_card_${member.userId}"),
        shape = RoundedCornerShape(22.dp),
        goldBorder = rank == 1 || member.hostApproved,
        onClick = onClick,
        contentPadding = PaddingValues(12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(rankAccent.copy(alpha = 0.16f))
                        .border(1.dp, rankAccent.copy(alpha = 0.5f), RoundedCornerShape(50))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "#$rank",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = rankAccent
                    )
                }
                if (isLive) {
                    LiveBadge()
                } else if (isOnline) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(VeloraEmerald)
                    )
                }
            }

            VeloraAvatar(
                imageUrl = member.avatarUrl,
                displayName = member.displayName,
                size = 64.dp,
                ringColors = if (member.hostApproved) {
                    listOf(VeloraGold, VeloraRose)
                } else {
                    listOf(VeloraViolet, VeloraAqua)
                },
                speaking = isLive,
                showOnlineDot = isOnline && !isLive
            )

            Text(
                text = member.displayName,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (member.hostApproved) {
                VerifiedHostBadge()
            } else {
                RolePillBadge(label = "LV.${member.level}", accent = VeloraViolet)
            }

            Text(
                text = metricLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                    .padding(vertical = 5.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Chat,
                    contentDescription = null,
                    tint = VeloraGold,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = stringResource(R.string.home_chat_host),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
