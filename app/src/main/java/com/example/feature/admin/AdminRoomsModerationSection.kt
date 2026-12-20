package com.example.feature.admin

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Report
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.common.AdminLogic
import com.example.core.designsystem.EmptyStatePanel
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.RolePillBadge
import com.example.data.models.ExtendedReport
import com.example.data.models.LiveRoom
import com.example.ui.theme.VeloraAqua
import com.example.ui.theme.VeloraCrimson
import com.example.ui.theme.VeloraEmerald
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraViolet

@Composable
fun AdminRoomsSection(
    rooms: List<LiveRoom>,
    onCloseRoom: (roomId: String, title: String) -> Unit
) {
    var statusFilter by remember { mutableStateOf("LIVE") }
    var query by remember { mutableStateOf("") }
    var inspecting by remember { mutableStateOf<LiveRoom?>(null) }

    val filtered = remember(rooms, statusFilter, query) {
        val q = query.trim().lowercase()
        rooms.filter { r ->
            val stOk = statusFilter == "ALL" || r.status.uppercase() == statusFilter
            val qOk = q.isEmpty() ||
                r.title.lowercase().contains(q) ||
                r.roomCode.lowercase().contains(q) ||
                r.hostName.lowercase().contains(q) ||
                r.id.lowercase().contains(q)
            stOk && qOk
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.MicOff, contentDescription = null, tint = VeloraAqua, modifier = Modifier.size(18.dp))
                Text(
                    text = stringResource(R.string.admin_no_private_audio),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            label = { Text("Search room title, code, ID, or host") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("admin_rooms_search_input")
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("LIVE", "CLOSED", "ALL").forEach { st ->
                FilterChip(selected = statusFilter == st, onClick = { statusFilter = st }, label = { Text(st) })
            }
        }
        if (filtered.isEmpty()) {
            EmptyStatePanel(
                icon = Icons.Rounded.GraphicEq,
                title = "No Rooms Found",
                subtitle = "No live or closed rooms match the selected filter."
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { room ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), onClick = { inspecting = room }) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(room.title, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                RolePillBadge(
                                    label = room.status,
                                    accent = if (room.status == "LIVE") VeloraEmerald else VeloraViolet
                                )
                            }
                            Text(
                                text = "Code: ${room.roomCode} · Host: ${room.hostName} · ${room.participantCount} inside · ${room.category}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${room.country} · ${room.language} · ${if (room.privateRoom) "Private" else "Public"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = VeloraGold
                            )
                            if (room.status == "LIVE") {
                                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                    TextButton(onClick = { onCloseRoom(room.id, room.title) }) {
                                        Text("Close Room", color = VeloraCrimson)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    inspecting?.let { r ->
        AlertDialog(
            onDismissRequest = { inspecting = null },
            title = { Text(r.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Room ID: ${r.id}", style = MaterialTheme.typography.bodySmall)
                    Text("Room Code: ${r.roomCode}", style = MaterialTheme.typography.bodySmall)
                    Text("Host: ${r.hostName} (${r.hostId})", style = MaterialTheme.typography.bodySmall)
                    Text("Status: ${r.status} · Participants: ${r.participantCount}/${r.seatCount}", style = MaterialTheme.typography.bodySmall)
                    Text("Description: ${r.description.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall)
                    Text("Created: ${r.createdAt?.toDate()?.toString() ?: "Pending"}", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                if (r.status == "LIVE") {
                    TextButton(onClick = {
                        onCloseRoom(r.id, r.title)
                        inspecting = null
                    }) { Text("Force Close", color = VeloraCrimson) }
                } else {
                    TextButton(onClick = { inspecting = null }) { Text("Close") }
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { inspecting = null }) { Text("Dismiss") }
            }
        )
    }
}

@Composable
fun AdminModerationSection(
    reports: List<ExtendedReport>,
    onUpdateReport: (reportId: String, status: String, notes: String, resolutionAction: String) -> Unit
) {
    var statusFilter by remember { mutableStateOf("ALL") }
    var categoryFilter by remember { mutableStateOf("ALL") }
    var activeReport by remember { mutableStateOf<ExtendedReport?>(null) }

    val filtered = remember(reports, statusFilter, categoryFilter) {
        reports.filter { r ->
            (statusFilter == "ALL" || r.status.uppercase() == statusFilter) &&
                (categoryFilter == "ALL" || r.category.uppercase() == categoryFilter)
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("ALL").plus(AdminLogic.REPORT_STATUSES).forEach { st ->
                FilterChip(selected = statusFilter == st, onClick = { statusFilter = st }, label = { Text(st.replace("_", " ")) })
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("ALL").plus(AdminLogic.REPORT_CATEGORIES).forEach { cat ->
                FilterChip(selected = categoryFilter == cat, onClick = { categoryFilter = cat }, label = { Text(cat.replace("_", " ")) })
            }
        }
        if (filtered.isEmpty()) {
            EmptyStatePanel(
                icon = Icons.Rounded.Report,
                title = "Moderation Queue Clear",
                subtitle = "No submitted reports match the selected status and category."
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { rep ->
                    val badgeColor = when (rep.status.uppercase()) {
                        "ESCALATED" -> VeloraCrimson
                        "RESOLVED", "CLOSED" -> VeloraEmerald
                        "IN_REVIEW" -> VeloraAqua
                        else -> VeloraGold
                    }
                    GlassCard(modifier = Modifier.fillMaxWidth(), onClick = { activeReport = rep }) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${rep.targetType}: ${rep.reason.ifBlank { rep.category }}", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                RolePillBadge(rep.status.replace("_", " "), badgeColor)
                            }
                            Text(
                                text = "Category: ${rep.category} · Target: ${rep.targetId}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (rep.details.isNotBlank()) {
                                Text(rep.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                            if (rep.investigationNotes.isNotBlank()) {
                                Text("Notes: ${rep.investigationNotes}", style = MaterialTheme.typography.labelSmall, color = VeloraAqua)
                            }
                        }
                    }
                }
            }
        }
    }

    activeReport?.let { rep ->
        var newStatus by remember { mutableStateOf(rep.status.ifBlank { "IN_REVIEW" }) }
        var notes by remember { mutableStateOf(rep.investigationNotes) }
        var resolutionAction by remember { mutableStateOf(rep.resolutionAction) }

        AlertDialog(
            onDismissRequest = { activeReport = null },
            title = { Text("Investigate Report") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Target ${rep.targetType}: ${rep.targetId}", style = MaterialTheme.typography.bodySmall)
                    Text("Reporter: ${rep.reporterId}", style = MaterialTheme.typography.labelSmall)
                    AdminLogic.REPORT_STATUSES.forEach { st ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = newStatus == st, onClick = { newStatus = st })
                            Text(st.replace("_", " "), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { if (it.length <= 500) notes = it },
                        label = { Text("Investigation notes") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = resolutionAction,
                        onValueChange = { if (it.length <= 200) resolutionAction = it },
                        label = { Text("Resolution action (e.g. WARN, CLOSE_ROOM, NONE)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateReport(rep.id, newStatus, notes.trim(), resolutionAction.trim())
                    activeReport = null
                }) { Text("Save Update") }
            },
            dismissButton = {
                TextButton(onClick = { activeReport = null }) { Text("Cancel") }
            }
        )
    }
}
