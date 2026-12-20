package com.example.feature.discover

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.common.UiState
import com.example.core.common.VeloraConstants
import com.example.core.designsystem.EmptyStatePanel
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.LiveBadge
import com.example.core.designsystem.RolePillBadge
import com.example.core.designsystem.SectionHeader
import com.example.core.designsystem.VeloraAvatar
import com.example.core.designsystem.VerifiedHostBadge
import com.example.core.designsystem.VipBadge
import com.example.data.models.Agency
import com.example.data.models.LiveRoom
import com.example.data.models.UserProfile
import com.example.ui.theme.VeloraAqua
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraRose
import com.example.ui.theme.VeloraViolet

@Composable
fun DiscoverScreen(
    currentUserId: String,
    roomsState: UiState<List<LiveRoom>>,
    membersState: UiState<List<UserProfile>>,
    agencies: List<Agency>,
    initialCategory: String = "All",
    onOpenRoom: (String) -> Unit,
    onMessageMember: (UserProfile) -> Unit,
    onSendFriendRequest: (UserProfile) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember(initialCategory) { mutableStateOf(initialCategory) }
    var selectedLanguage by remember { mutableStateOf("All") }

    val rooms = (roomsState as? UiState.Success)?.data.orEmpty().filter { room ->
        val matchesQuery = query.isBlank() ||
            room.title.contains(query, true) ||
            room.hostName.contains(query, true) ||
            room.category.contains(query, true)
        val matchesCat = selectedCategory == "All" || room.category.equals(selectedCategory, true)
        val matchesLang = selectedLanguage == "All" || room.language.equals(selectedLanguage, true)
        matchesQuery && matchesCat && matchesLang
    }

    val members = (membersState as? UiState.Success)?.data.orEmpty().filter { m ->
        m.userId != currentUserId &&
            (query.isBlank() || m.displayName.contains(query, true) || m.username.contains(query, true) || m.numericId.contains(query, true)) &&
            (selectedLanguage == "All" || m.language.equals(selectedLanguage, true))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.discover_title),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.discover_search_hint)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = VeloraGold) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VeloraGold,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                    focusedContainerColor = Color.White.copy(alpha = 0.05f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.04f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("discover_search_input")
            )
        }

        // Category filters
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (listOf("All") + VeloraConstants.ROOM_CATEGORIES).forEach { cat ->
                    FilterPill(
                        label = cat,
                        selected = selectedCategory == cat,
                        accent = VeloraGold,
                        onClick = { selectedCategory = cat }
                    )
                }
            }
        }

        // Language filters
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (listOf("All") + VeloraConstants.LANGUAGES).forEach { lang ->
                    FilterPill(
                        label = lang,
                        selected = selectedLanguage == lang,
                        accent = VeloraRose,
                        onClick = { selectedLanguage = lang }
                    )
                }
            }
        }

        // Matching Live Rooms
        item { SectionHeader(title = "Trending Rooms (${rooms.size})") }
        if (rooms.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No live rooms match your current filter. Try clearing filters or create a new stage from the Live tab.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(rooms, key = { "r_${it.id}" }) { room ->
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onOpenRoom(room.id) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VeloraAvatar(
                            imageUrl = room.hostAvatarUrl,
                            displayName = room.hostName,
                            size = 50.dp,
                            ringColors = listOf(VeloraRose, VeloraGold)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                LiveBadge()
                                RolePillBadge(room.category, accent = VeloraViolet)
                            }
                            Text(
                                text = room.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${room.hostName} · ${room.language} · ${room.participantCount} listening",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Matching People / Hosts
        item { SectionHeader(title = stringResource(R.string.discover_new_users)) }
        if (members.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.Search,
                    title = "No Members Found",
                    subtitle = "New members who sign in with Google will appear in Discover."
                )
            }
        } else {
            items(members, key = { "m_${it.userId}" }) { member ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VeloraAvatar(
                            imageUrl = member.avatarUrl,
                            displayName = member.displayName,
                            size = 50.dp,
                            showOnlineDot = member.onlineStatus == "online" || member.onlineStatus == "live"
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = member.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (member.hostApproved) VerifiedHostBadge()
                                if (member.vipTier != "NONE") VipBadge(member.vipTier)
                            }
                            Text(
                                text = "@${member.username} · ID ${member.numericId} · ${member.language}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { onSendFriendRequest(member) }) {
                            Icon(
                                Icons.Rounded.PersonAdd,
                                contentDescription = "Add friend",
                                tint = VeloraGold,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        IconButton(onClick = { onMessageMember(member) }) {
                            Icon(
                                Icons.Rounded.ChatBubbleOutline,
                                contentDescription = "Message",
                                tint = VeloraAqua,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }

        // Agencies section
        if (agencies.isNotEmpty()) {
            item { SectionHeader(title = stringResource(R.string.discover_agencies)) }
            items(agencies, key = { "a_${it.id}" }) { agency ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.Apartment, contentDescription = null, tint = VeloraGold, modifier = Modifier.size(32.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(agency.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                "${agency.region} · ${agency.memberCount} hosts · ${agency.description}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterPill(label: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    val bg = if (selected) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f)
    val border = if (selected) accent else Color.White.copy(alpha = 0.14f)
    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    )
}
