package com.example.feature.economy

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.common.EconomyStats
import com.example.core.designsystem.EmptyStatePanel
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.RolePillBadge
import com.example.core.designsystem.VeloraAvatar
import com.example.core.designsystem.VeloraBackdrop
import com.example.data.models.DailyTask
import com.example.data.models.LeaderboardEntry
import com.example.ui.theme.VeloraAqua
import com.example.ui.theme.VeloraEmerald
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraRose

@Composable
private fun SubScreenTopBar(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.action_back),
                tint = MaterialTheme.colorScheme.onBackground
            )
        }
        Text(title, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
    }
}

@Composable
fun DailyTasksScreen(
    tasks: List<DailyTask>,
    onClaimTask: (String) -> Unit,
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
            item { SubScreenTopBar(stringResource(R.string.profile_daily_tasks), onBack) }
            if (tasks.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Rounded.TaskAlt,
                        title = "Missions Sync From Server",
                        subtitle = "Reward claims are validated server-side via VeloraBackendApi.claimDailyReward() to prevent duplicate claims."
                    )
                }
            } else {
                items(tasks, key = { it.id }) { task ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(task.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text(task.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                RolePillBadge("+${task.rewardCoins} bonus", accent = VeloraGold)
                                TextButton(onClick = { onClaimTask(task.id) }) {
                                    Text("Claim", color = VeloraEmerald)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LeaderboardsScreen(
    weekly: List<LeaderboardEntry>,
    monthly: List<LeaderboardEntry>,
    myStats: EconomyStats,
    onBack: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    val entries = if (tab == 0) weekly else monthly

    VeloraBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SubScreenTopBar(stringResource(R.string.profile_leaderboards), onBack)

            // Personal Gift Statistics Summary (private to current user)
            GlassCard(modifier = Modifier.fillMaxWidth(), goldBorder = true) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Your Gift Statistics", style = MaterialTheme.typography.titleSmall, color = VeloraGold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Sent", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${myStats.giftsSentCount} gifts", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = VeloraRose)
                            Text("%,d coins".format(myStats.coinsSpentOnGifts), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column {
                            Text("Received", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${myStats.giftsReceivedCount} gifts", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = VeloraEmerald)
                            Text("%,d coins".format(myStats.coinsReceivedFromGifts), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("This Month", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("+%,d".format(myStats.monthlyCoinsReceived), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = VeloraAqua)
                            Text("-%,d".format(myStats.monthlyCoinsSpent), style = MaterialTheme.typography.labelSmall, color = VeloraRose)
                        }
                    }
                }
            }

            TabRow(selectedTabIndex = tab, containerColor = Color.Transparent, contentColor = VeloraGold) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Weekly") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Monthly") })
            }
            if (entries.isEmpty()) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    EmptyStatePanel(
                        icon = Icons.Rounded.Leaderboard,
                        title = "Rankings Calculating",
                        subtitle = "Server-calculated weekly and monthly gift rankings appear here automatically."
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(entries, key = { it.id }) { entry ->
                        GlassCard(modifier = Modifier.fillMaxWidth(), goldBorder = entry.rank <= 3L) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text("#${entry.rank}", style = MaterialTheme.typography.titleLarge, color = VeloraGold)
                                VeloraAvatar(entry.avatarUrl, entry.displayName, size = 44.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.displayName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                    Text(entry.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("%,d pts".format(entry.score), style = MaterialTheme.typography.labelLarge, color = VeloraRose)
                            }
                        }
                    }
                }
            }
        }
    }
}
