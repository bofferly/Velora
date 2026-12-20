package com.example.feature.profile

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.common.UserRole
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.RolePillBadge
import com.example.core.designsystem.VeloraAvatar
import com.example.core.designsystem.VeloraBackdrop
import com.example.core.designsystem.VeloraGradientButton
import com.example.core.designsystem.VerifiedHostBadge
import com.example.core.designsystem.VipBadge
import com.example.data.models.UserProfile
import com.example.data.models.Wallet
import com.example.ui.theme.VeloraAqua
import com.example.ui.theme.VeloraCrimson
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraRose
import com.example.ui.theme.VeloraViolet

@Composable
fun ProfileScreen(
    profile: UserProfile?,
    wallet: Wallet?,
    isAdmin: Boolean,
    onEditProfile: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenGifts: () -> Unit,
    onOpenVip: () -> Unit,
    onOpenLevels: () -> Unit = {},
    onOpenHostCenter: () -> Unit,
    onOpenAgencyCenter: () -> Unit,
    onOpenBdCenter: () -> Unit,
    onOpenAdminConsole: () -> Unit,
    onOpenLeaderboards: () -> Unit,
    onOpenDailyTasks: () -> Unit,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit
) {
    val role = UserRole.safeParse(profile?.role)
    val xpProgress = ((profile?.xp ?: 0L) % 1000L) / 1000f

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile Header Card
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                goldBorder = true
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(onClick = onEditProfile, modifier = Modifier.testTag("edit_profile_button")) {
                            Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.profile_edit), tint = VeloraGold)
                        }
                    }
                    VeloraAvatar(
                        imageUrl = profile?.avatarUrl,
                        displayName = profile?.displayName ?: "V",
                        size = 86.dp,
                        ringColors = listOf(VeloraGold, VeloraRose, VeloraViolet),
                        showOnlineDot = true
                    )
                    Text(
                        text = profile?.displayName ?: "Velora Member",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "@${profile?.username ?: "member"} · ID ${profile?.numericId ?: "--------"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = VeloraGold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RolePillBadge(role.label, accent = VeloraViolet)
                        if (profile?.hostApproved == true) VerifiedHostBadge()
                        if (profile != null && profile.vipTier != "NONE") VipBadge(profile.vipTier)
                    }
                    if (!profile?.bio.isNullOrBlank()) {
                        Text(
                            text = profile?.bio ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    // XP progress bar
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Level ${profile?.level ?: 1L}", style = MaterialTheme.typography.labelMedium, color = VeloraGold)
                            Text("${profile?.xp ?: 0L} XP", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        LinearProgressIndicator(
                            progress = { xpProgress },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                            color = VeloraGold,
                            trackColor = Color.White.copy(alpha = 0.12f)
                        )
                    }
                    // Counters row
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        ProfileStat("Followers", (profile?.followersCount ?: 0L).toString())
                        ProfileStat("Following", (profile?.followingCount ?: 0L).toString())
                        ProfileStat("Gifts", (profile?.giftsReceivedCount ?: 0L).toString())
                        ProfileStat("Coins", (wallet?.coinBalance ?: 0L).toString())
                    }
                }
            }
        }

        // Economy & Perks
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 4.dp)) {
                Column {
                    ProfileMenuRow(Icons.Rounded.MonetizationOn, stringResource(R.string.profile_wallet), VeloraGold, "${wallet?.coinBalance ?: 0L} coins", onOpenWallet)
                    ProfileMenuRow(Icons.Rounded.CardGiftcard, stringResource(R.string.profile_gifts), VeloraRose, "Store", onOpenGifts)
                    ProfileMenuRow(Icons.Rounded.AutoAwesome, stringResource(R.string.profile_vip), VeloraViolet, profile?.vipTier ?: "NONE", onOpenVip)
                    ProfileMenuRow(Icons.Rounded.MilitaryTech, stringResource(R.string.profile_levels), VeloraGold, "Lv.${profile?.level ?: 1L}", onOpenLevels)
                    ProfileMenuRow(Icons.Rounded.TaskAlt, stringResource(R.string.profile_daily_tasks), VeloraAqua, "Missions", onOpenDailyTasks)
                    ProfileMenuRow(Icons.Rounded.Leaderboard, stringResource(R.string.profile_leaderboards), VeloraGold, "Rankings", onOpenLeaderboards)
                }
            }
        }

        // Business Centers (Host, Agency, BD, Admin)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 4.dp)) {
                Column {
                    ProfileMenuRow(Icons.Rounded.Mic, stringResource(R.string.profile_host_center), VeloraAqua, if (profile?.hostApproved == true) "Approved" else "Apply", onOpenHostCenter)
                    ProfileMenuRow(Icons.Rounded.Apartment, stringResource(R.string.profile_agency_center), VeloraGold, "Manage", onOpenAgencyCenter)
                    ProfileMenuRow(Icons.Rounded.BusinessCenter, stringResource(R.string.profile_bd_center), VeloraRose, "BD Portal", onOpenBdCenter)
                    if (isAdmin || role == UserRole.MODERATOR) {
                        ProfileMenuRow(
                            Icons.Rounded.AdminPanelSettings,
                            stringResource(R.string.admin_portal_title),
                            VeloraCrimson,
                            role.label,
                            onOpenAdminConsole
                        )
                    }
                }
            }
        }

        // Settings & Sign Out
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 4.dp)) {
                Column {
                    ProfileMenuRow(Icons.Rounded.Settings, stringResource(R.string.profile_settings), VeloraViolet, "", onOpenSettings)
                    ProfileMenuRow(Icons.AutoMirrored.Rounded.Logout, stringResource(R.string.profile_sign_out), VeloraCrimson, "", onSignOut)
                }
            }
        }
    }
}

@Composable
private fun ProfileStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    label: String,
    accent: Color,
    trailing: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.25f), accent.copy(alpha = 0.08f)))),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        }
        Text(label, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        if (trailing.isNotBlank()) {
            Text(trailing, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun EditProfileScreen(
    profile: UserProfile?,
    onBack: () -> Unit,
    onSave: (displayName: String, username: String, bio: String, country: String, language: String) -> Unit
) {
    var displayName by remember(profile) { mutableStateOf(profile?.displayName.orEmpty()) }
    var username by remember(profile) { mutableStateOf(profile?.username.orEmpty()) }
    var bio by remember(profile) { mutableStateOf(profile?.bio.orEmpty()) }
    var country by remember(profile) { mutableStateOf(profile?.country ?: "Global") }
    var language by remember(profile) { mutableStateOf(profile?.language ?: "English") }

    VeloraBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back), tint = MaterialTheme.colorScheme.onBackground)
                }
                Text(stringResource(R.string.profile_edit), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
            }
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(value = displayName, onValueChange = { if (it.length <= 60) displayName = it }, label = { Text("Display Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = username, onValueChange = { if (it.length <= 40) username = it }, label = { Text("Username") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bio, onValueChange = { if (it.length <= 240) bio = it }, label = { Text("Bio") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = country, onValueChange = { if (it.length <= 60) country = it }, label = { Text("Country") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = language, onValueChange = { if (it.length <= 40) language = it }, label = { Text("Language") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            }
            Spacer(Modifier.height(6.dp))
            VeloraGradientButton(
                text = stringResource(R.string.action_save),
                enabled = displayName.isNotBlank() && username.length >= 2,
                modifier = Modifier.fillMaxWidth(),
                onClick = { onSave(displayName, username, bio, country, language) }
            )
        }
    }
}
