package com.example.feature.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.core.common.UiState
import com.example.core.common.VeloraConstants
import com.example.core.designsystem.EmptyStatePanel
import com.example.core.designsystem.ErrorStatePanel
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.LiveBadge
import com.example.core.designsystem.LoadingStatePanel
import com.example.core.designsystem.SectionHeader
import com.example.core.designsystem.VeloraAvatar
import com.example.core.designsystem.VeloraGradientButton
import com.example.core.designsystem.VipBadge
import com.example.data.models.DailyTask
import com.example.data.models.LiveRoom
import com.example.data.models.UserProfile
import com.example.data.models.Wallet
import com.example.ui.theme.VeloraAqua
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraObsidian
import com.example.ui.theme.VeloraRose
import com.example.ui.theme.VeloraViolet
import java.util.Calendar

@Composable
fun HomeScreen(
    profileState: UiState<UserProfile?>,
    roomsState: UiState<List<LiveRoom>>,
    membersState: UiState<List<UserProfile>>,
    wallet: Wallet?,
    dailyTasks: List<DailyTask>,
    unreadNotifications: Int,
    onCreateRoom: () -> Unit,
    onOpenRoom: (String) -> Unit,
    onOpenLive: () -> Unit,
    onOpenDiscover: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenRewards: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenVip: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    onCategorySelected: (String) -> Unit,
    onMessageMember: (UserProfile) -> Unit
) {
    val profile = (profileState as? UiState.Success)?.data
    val rooms = (roomsState as? UiState.Success)?.data.orEmpty()
    val rawMembers = (membersState as? UiState.Success)?.data.orEmpty()

    val featuredRooms = remember(rooms) {
        rooms.sortedWith(
            compareByDescending<LiveRoom> { it.participantCount }
                .thenByDescending { it.createdAt?.seconds ?: 0L }
        )
    }

    val popularHosts = remember(rawMembers, profile?.userId) {
        rawMembers
            .filter { it.userId != profile?.userId }
            .sortedWith(
                compareByDescending<UserProfile> { it.hostApproved }
                    .thenByDescending { it.onlineStatus.equals("live", ignoreCase = true) }
                    .thenByDescending { it.giftsReceivedCount }
                    .thenByDescending { it.followersCount }
                    .thenByDescending { it.level }
            )
    }

    val greetingRes = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 0..11 -> R.string.home_greeting_morning
            in 12..16 -> R.string.home_greeting_afternoon
            else -> R.string.home_greeting_evening
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 1. Luxury Greeting Header + ID + Shimmering Coin Balance Pill + Notification Bell
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenProfile)
                        .testTag("home_profile_button")
                        .padding(vertical = 4.dp, horizontal = 2.dp)
                ) {
                    VeloraAvatar(
                        imageUrl = profile?.avatarUrl,
                        displayName = profile?.displayName ?: "V",
                        size = 48.dp,
                        ringColors = listOf(VeloraGold, VeloraRose),
                        showOnlineDot = true
                    )
                    Column {
                        Text(
                            text = stringResource(greetingRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = profile?.displayName?.ifBlank { "Velora Member" } ?: "Velora Member",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (profile != null && profile.vipTier != "NONE") {
                                VipBadge(profile.vipTier)
                            }
                        }
                        if (!profile?.numericId.isNullOrBlank()) {
                            Text(
                                text = "ID ${profile?.numericId}",
                                style = MaterialTheme.typography.labelSmall,
                                color = VeloraGold
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    CoinBalancePill(
                        coinBalance = wallet?.coinBalance ?: 0L,
                        onClick = onOpenWallet
                    )
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("home_notifications_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadNotifications > 0) {
                                    Badge(containerColor = VeloraRose) {
                                        Text(unreadNotifications.coerceAtMost(99).toString())
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Notifications,
                                contentDescription = stringResource(R.string.cd_notifications),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }
        }

        // 2. Hero Live Stage Spotlight Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(194.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            listOf(VeloraGold.copy(alpha = 0.65f), VeloraRose.copy(alpha = 0.42f), VeloraViolet.copy(alpha = 0.4f))
                        ),
                        shape = RoundedCornerShape(26.dp)
                    )
                    .clickable(onClick = onCreateRoom)
                    .testTag("home_hero_banner")
            ) {
                Image(
                    painter = painterResource(R.drawable.img_hero_stage_1797800961565),
                    contentDescription = stringResource(R.string.home_hero_title),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                0.0f to VeloraObsidian.copy(alpha = 0.94f),
                                0.58f to VeloraObsidian.copy(alpha = 0.60f),
                                1.0f to Color.Transparent
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LiveBadge()
                            SoundwaveEqualizer(color = VeloraGold)
                        }
                        Text(
                            text = stringResource(R.string.home_hero_title),
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.home_hero_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.84f),
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth(0.74f)
                        )
                    }
                    VeloraGradientButton(
                        text = stringResource(R.string.home_hero_cta),
                        icon = Icons.Rounded.Mic,
                        onClick = onCreateRoom,
                        testTag = "home_start_room_button",
                        modifier = Modifier.width(184.dp)
                    )
                }
            }
        }

        // 3. Coin Balance Vault & Live Telemetry Row
        item {
            HomeVaultTelemetryRow(
                coinBalance = wallet?.coinBalance ?: 0L,
                bonusBalance = wallet?.bonusBalance ?: 0L,
                liveRoomsCount = featuredRooms.size,
                creatorsCount = popularHosts.size,
                onOpenWallet = onOpenWallet,
                onOpenLive = onOpenLive
            )
        }

        // 4. Bespoke Luxury Daily Rewards Banner
        item {
            DailyRewardsBanner(
                dailyTasks = dailyTasks,
                onClick = onOpenRewards
            )
        }

        // 5. Quick Utility Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Rounded.TaskAlt,
                    label = "Rewards",
                    accent = VeloraRose,
                    onClick = onOpenRewards,
                    testTag = "home_quick_rewards",
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Rounded.Leaderboard,
                    label = "Rankings",
                    accent = VeloraGold,
                    onClick = onOpenLeaderboard,
                    testTag = "home_quick_rankings",
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Rounded.AutoAwesome,
                    label = "VIP Club",
                    accent = VeloraViolet,
                    onClick = onOpenVip,
                    testTag = "home_quick_vip",
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Rounded.CardGiftcard,
                    label = "Wallet",
                    accent = VeloraAqua,
                    onClick = onOpenWallet,
                    testTag = "home_quick_wallet",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 6. Featured Live Voice Rooms
        item {
            SectionHeader(
                title = stringResource(R.string.home_featured_rooms),
                actionText = if (featuredRooms.isNotEmpty()) {
                    stringResource(R.string.home_see_all)
                } else {
                    stringResource(R.string.live_create_room)
                },
                onActionClick = if (featuredRooms.isNotEmpty()) onOpenLive else onCreateRoom
            )
        }
        when (roomsState) {
            UiState.Loading -> item { LoadingStatePanel() }
            is UiState.Error -> item {
                ErrorStatePanel(message = roomsState.message, onRetry = onOpenLive)
            }
            is UiState.Success -> {
                if (featuredRooms.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Rounded.Mic,
                            title = stringResource(R.string.live_empty_title),
                            subtitle = stringResource(R.string.live_empty_subtitle),
                            actionLabel = stringResource(R.string.live_create_room),
                            onAction = onCreateRoom
                        )
                    }
                } else {
                    item {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.testTag("home_featured_rooms_carousel")
                        ) {
                            itemsIndexed(featuredRooms.take(10), key = { _, room -> room.id }) { index, room ->
                                FeaturedRoomCard(
                                    room = room,
                                    isSpotlight = index == 0,
                                    onClick = { onOpenRoom(room.id) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7. Popular Hosts Carousel
        item {
            SectionHeader(
                title = stringResource(R.string.home_popular_hosts),
                actionText = stringResource(R.string.home_see_all),
                onActionClick = onOpenDiscover
            )
        }
        when (membersState) {
            UiState.Loading -> item { LoadingStatePanel() }
            is UiState.Error -> item {
                Text(
                    text = membersState.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
            is UiState.Success -> {
                if (popularHosts.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = stringResource(R.string.home_empty_hosts),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    item {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.testTag("home_popular_hosts_carousel")
                        ) {
                            itemsIndexed(popularHosts.take(12), key = { _, member -> member.userId }) { index, member ->
                                PopularHostCard(
                                    member = member,
                                    rank = index + 1,
                                    onClick = { onMessageMember(member) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 8. Explore Categories Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = stringResource(R.string.home_categories))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    VeloraConstants.ROOM_CATEGORIES.forEach { category ->
                        GlassCard(
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            onClick = { onCategorySelected(category) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("home_category_${category.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Icon(
                                    imageVector = categoryIcon(category),
                                    contentDescription = null,
                                    tint = VeloraGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = category,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        onClick = onClick,
        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 6.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f))
                    .border(1.dp, accent.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(19.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
