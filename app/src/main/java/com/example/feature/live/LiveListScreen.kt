package com.example.feature.live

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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.R
import com.example.core.common.UiState
import com.example.core.common.VeloraConstants
import com.example.core.designsystem.EmptyStatePanel
import com.example.core.designsystem.ErrorStatePanel
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.LiveBadge
import com.example.core.designsystem.LoadingStatePanel
import com.example.core.designsystem.RolePillBadge
import com.example.core.designsystem.VeloraAvatar
import com.example.core.designsystem.roomCoverDrawableRes
import com.example.data.models.LiveRoom
import com.example.ui.theme.VeloraAqua
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraObsidian
import com.example.ui.theme.VeloraRose
import com.example.ui.theme.VeloraViolet

@Composable
fun LiveListScreen(
    roomsState: UiState<List<LiveRoom>>,
    onCreateRoom: () -> Unit,
    onOpenRoom: (String) -> Unit,
    onJoinByCode: (String) -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    var activeTab by remember { mutableIntStateOf(0) } // 0=All, 1=Trending, 2=Recommended
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedLanguage by remember { mutableStateOf("All") }
    var selectedCountry by remember { mutableStateOf("All") }
    var showFiltersDialog by remember { mutableStateOf(false) }
    var showJoinByCodeDialog by remember { mutableStateOf(false) }
    var codeInput by remember { mutableStateOf("") }

    val hasExtraFilters = selectedLanguage != "All" || selectedCountry != "All"

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreateRoom,
                containerColor = VeloraGold,
                contentColor = VeloraObsidian,
                modifier = Modifier
                    .padding(bottom = 84.dp)
                    .testTag("live_create_room_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.live_create_room))
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding(), start = 16.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.live_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showJoinByCodeDialog = true },
                        modifier = Modifier.testTag("live_join_code_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tag,
                            contentDescription = "Join by Room ID",
                            tint = VeloraGold
                        )
                    }
                    IconButton(
                        onClick = { showFiltersDialog = true },
                        modifier = Modifier.testTag("live_filters_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Filter rooms",
                            tint = if (hasExtraFilters) VeloraRose else MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }

            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search title, host, or room ID…", maxLines = 1) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = VeloraGold) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("live_search_input")
            )

            // All / Trending / Recommended tabs
            TabRow(
                selectedTabIndex = activeTab,
                containerColor = Color.Transparent,
                contentColor = VeloraGold
            ) {
                listOf("All", "Trending", "Recommended").forEachIndexed { idx, label ->
                    Tab(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        text = { Text(label, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }

            // Category chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (listOf("All") + VeloraConstants.ROOM_CATEGORIES).forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VeloraGold.copy(alpha = 0.22f),
                            selectedLabelColor = VeloraGold
                        ),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }

            when (roomsState) {
                UiState.Loading -> LoadingStatePanel()
                is UiState.Error -> ErrorStatePanel(message = roomsState.message, onRetry = onCreateRoom)
                is UiState.Success -> {
                    val q = searchQuery.trim().lowercase()
                    val filtered = remember(roomsState.data, q, activeTab, selectedCategory, selectedLanguage, selectedCountry) {
                        val base = roomsState.data.filter { room ->
                            val matchesCat = selectedCategory == "All" || room.category.equals(selectedCategory, ignoreCase = true)
                            val matchesLang = selectedLanguage == "All" || room.language.equals(selectedLanguage, ignoreCase = true)
                            val matchesCountry = selectedCountry == "All" || room.country.equals(selectedCountry, ignoreCase = true)
                            val matchesSearch = q.isEmpty() ||
                                room.title.lowercase().contains(q) ||
                                room.hostName.lowercase().contains(q) ||
                                room.roomCode.lowercase().contains(q) ||
                                room.id.lowercase().contains(q) ||
                                room.category.lowercase().contains(q)
                            matchesCat && matchesLang && matchesCountry && matchesSearch
                        }
                        when (activeTab) {
                            1 -> base.sortedByDescending { it.participantCount }
                            2 -> base.sortedWith(
                                compareByDescending<LiveRoom> { !it.privateRoom }
                                    .thenByDescending { it.participantCount }
                                    .thenByDescending { it.createdAt?.seconds ?: 0L }
                            )
                            else -> base.sortedByDescending { it.createdAt?.seconds ?: 0L }
                        }
                    }

                    if (filtered.isEmpty()) {
                        EmptyStatePanel(
                            icon = Icons.Rounded.Mic,
                            title = if (roomsState.data.isEmpty()) stringResource(R.string.live_empty_title) else "No Matching Rooms",
                            subtitle = if (roomsState.data.isEmpty()) {
                                stringResource(R.string.live_empty_subtitle)
                            } else {
                                "Try clearing your search or language/country filters."
                            },
                            actionLabel = if (roomsState.data.isEmpty()) stringResource(R.string.live_create_room) else "Clear Filters",
                            onAction = {
                                if (roomsState.data.isEmpty()) {
                                    onCreateRoom()
                                } else {
                                    searchQuery = ""
                                    selectedCategory = "All"
                                    selectedLanguage = "All"
                                    selectedCountry = "All"
                                }
                            }
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 160.dp),
                            contentPadding = PaddingValues(bottom = 112.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(filtered, key = { it.id }) { room ->
                                LiveGridCard(room = room, onClick = { onOpenRoom(room.id) })
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFiltersDialog) {
        AlertDialog(
            onDismissRequest = { showFiltersDialog = false },
            title = { Text("Filter Live Rooms") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Language", style = MaterialTheme.typography.titleSmall, color = VeloraGold)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (listOf("All") + VeloraConstants.LANGUAGES).forEach { lang ->
                            FilterChip(
                                selected = selectedLanguage == lang,
                                onClick = { selectedLanguage = lang },
                                label = { Text(lang) }
                            )
                        }
                    }
                    Text("Country", style = MaterialTheme.typography.titleSmall, color = VeloraGold)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (listOf("All") + VeloraConstants.COUNTRIES).forEach { country ->
                            FilterChip(
                                selected = selectedCountry == country,
                                onClick = { selectedCountry = country },
                                label = { Text(country) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFiltersDialog = false }) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = {
                    selectedLanguage = "All"
                    selectedCountry = "All"
                    showFiltersDialog = false
                }) { Text("Reset") }
            }
        )
    }

    if (showJoinByCodeDialog) {
        AlertDialog(
            onDismissRequest = { showJoinByCodeDialog = false },
            title = { Text("Join by Room ID") },
            text = {
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { codeInput = it.take(64) },
                    label = { Text("Room Code or ID (e.g. VL7K2P9)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = codeInput.isNotBlank(),
                    onClick = {
                        val trimmed = codeInput.trim()
                        showJoinByCodeDialog = false
                        codeInput = ""
                        onJoinByCode(trimmed)
                    }
                ) { Text(stringResource(R.string.action_join)) }
            },
            dismissButton = {
                TextButton(onClick = { showJoinByCodeDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun LiveGridCard(room: LiveRoom, onClick: () -> Unit) {
    val displayCode = room.roomCode.ifBlank { room.id.take(6).uppercase() }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(222.dp)
            .clip(RoundedCornerShape(22.dp))
            .border(
                1.dp,
                Brush.linearGradient(listOf(Color.White.copy(alpha = 0.22f), VeloraViolet.copy(alpha = 0.2f))),
                RoundedCornerShape(22.dp)
            )
            .clickable(onClick = onClick)
            .testTag("live_grid_card_${room.id}")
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
                        0.0f to Color.Black.copy(alpha = 0.35f),
                        0.45f to Color.Black.copy(alpha = 0.2f),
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
                LiveBadge()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (room.privateRoom) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(VeloraObsidian.copy(alpha = 0.65f))
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = "Private room", tint = VeloraGold, modifier = Modifier.size(12.dp))
                        }
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.55f))
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Rounded.Group, contentDescription = null, tint = VeloraGold, modifier = Modifier.size(12.dp))
                        Text(room.participantCount.toString(), style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RolePillBadge(room.category, accent = VeloraRose)
                    Text(
                        text = displayCode,
                        style = MaterialTheme.typography.labelSmall,
                        color = VeloraAqua,
                        maxLines = 1
                    )
                }
                Text(
                    text = room.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VeloraAvatar(room.hostAvatarUrl, room.hostName, size = 24.dp, ringColors = listOf(VeloraGold, VeloraRose))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = room.hostName,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${room.seatCount} seats · ${room.language}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.7f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
