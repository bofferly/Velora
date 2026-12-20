package com.example.feature.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.EmptyStatePanel
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.VeloraGradientButton
import com.example.data.models.Agency
import com.example.data.models.AgencyApplication
import com.example.data.models.BDAgencyAssignment
import com.example.data.models.BusinessDeveloper
import com.example.data.models.HostApplication
import com.example.data.models.HostProfile
import com.example.feature.business.AppStatusBadge
import com.example.ui.theme.VeloraAqua
import com.example.ui.theme.VeloraCrimson
import com.example.ui.theme.VeloraEmerald
import com.example.ui.theme.VeloraGold

@Composable
fun AdminHostsOpsSection(
    hosts: List<HostProfile>,
    hostApps: List<HostApplication>,
    onReviewHostApp: (appId: String, decision: String, reason: String) -> Unit,
    onReassignHostAgency: (hostUserId: String, agencyId: String, reason: String) -> Unit,
    onUserAction: (userId: String, action: String, reason: String) -> Unit
) {
    var reassignTarget by remember { mutableStateOf<HostProfile?>(null) }
    var suspendTarget by remember { mutableStateOf<Pair<HostProfile, String>?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Host Applications (${hostApps.size})",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        if (hostApps.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("No host applications submitted yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            items(hostApps, key = { it.id }) { app ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(app.displayName.ifBlank { app.username }, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            AppStatusBadge(app.status)
                        }
                        Text("${app.country} · ${app.language} · Agency: ${app.agencyName.ifBlank { "Independent" }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (app.introduction.isNotBlank()) Text(app.introduction, style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { onReviewHostApp(app.id, "APPROVED", "Approved by admin") }) {
                                Text("Approve", color = VeloraEmerald)
                            }
                            TextButton(onClick = { onReviewHostApp(app.id, "REJECTED", "Did not meet criteria") }) {
                                Text("Reject", color = VeloraCrimson)
                            }
                            TextButton(onClick = { onReviewHostApp(app.id, "SUSPENDED", "Suspended during review") }) {
                                Text("Suspend", color = VeloraGold)
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Active & Registered Hosts (${hosts.size})",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        if (hosts.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.Mic,
                    title = "No Host Profiles",
                    subtitle = "Approved hosts appear here with live hours, gift stats, and agency assignment."
                )
            }
        } else {
            items(hosts, key = { it.id.ifBlank { it.userId } }) { h ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${h.displayName} (${h.hostCode})", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            AppStatusBadge(h.status)
                        }
                        Text(
                            text = "Agency: ${h.agencyName.ifBlank { "Independent" }} · Live: ${h.totalLiveMinutes}m · Gifts: ${h.totalGiftsReceived} (${h.totalGiftCoins} coins)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { reassignTarget = h }) { Text("Reassign Agency", color = VeloraAqua) }
                            TextButton(onClick = { suspendTarget = h to "SUSPEND" }) { Text("Suspend", color = VeloraCrimson) }
                            TextButton(onClick = { suspendTarget = h to "RESTORE" }) { Text("Restore", color = VeloraEmerald) }
                        }
                    }
                }
            }
        }
    }

    reassignTarget?.let { h ->
        var newAgencyId by remember { mutableStateOf(h.agencyId) }
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reassignTarget = null },
            title = { Text("Reassign ${h.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newAgencyId, onValueChange = { newAgencyId = it }, label = { Text("Target Agency ID (blank = Independent)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Reason") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(enabled = reason.trim().length >= 3, onClick = {
                    onReassignHostAgency(h.userId, newAgencyId.trim(), reason.trim())
                    reassignTarget = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { reassignTarget = null }) { Text("Cancel") } }
        )
    }

    suspendTarget?.let { (h, act) ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { suspendTarget = null },
            title = { Text("$act host ${h.displayName}?") },
            text = { OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Reason") }, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                TextButton(enabled = reason.trim().length >= 3, onClick = {
                    onUserAction(h.userId, act, reason.trim())
                    suspendTarget = null
                }) { Text("Confirm") }
            },
            dismissButton = { TextButton(onClick = { suspendTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AdminAgenciesOpsSection(
    isSuperAdmin: Boolean,
    agencies: List<Agency>,
    agencyApps: List<AgencyApplication>,
    onReviewAgencyApp: (appId: String, decision: String, reason: String) -> Unit,
    onSetAgencySuspended: (agencyId: String, suspend: Boolean, reason: String) -> Unit,
    onAssignBd: (agencyId: String, bdUserId: String) -> Unit,
    onTransferOwner: (agencyId: String, newOwnerId: String, reason: String) -> Unit
) {
    var assignBdTarget by remember { mutableStateOf<Agency?>(null) }
    var transferTarget by remember { mutableStateOf<Agency?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Agency Applications (${agencyApps.size})", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
        }
        items(agencyApps, key = { it.id }) { app ->
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(app.agencyName, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        AppStatusBadge(app.status)
                    }
                    Text("Owner: ${app.ownerName.ifBlank { app.ownerId }} · ${app.country} / ${app.region}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { onReviewAgencyApp(app.id, "APPROVED", "Approved by admin") }) { Text("Approve", color = VeloraEmerald) }
                        TextButton(onClick = { onReviewAgencyApp(app.id, "REJECTED", "Rejected by admin") }) { Text("Reject", color = VeloraCrimson) }
                    }
                }
            }
        }

        item {
            Text("Agencies Directory (${agencies.size})", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
        }
        if (agencies.isEmpty()) {
            item {
                EmptyStatePanel(Icons.Rounded.Apartment, "No Agencies Yet", "Approved agencies appear here for oversight and BD assignment.")
            }
        } else {
            items(agencies, key = { it.id }) { ag ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${ag.name} (${ag.agencyCode})", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            AppStatusBadge(ag.status)
                        }
                        Text("Owner: ${ag.ownerName.ifBlank { ag.ownerId }} · BD: ${ag.bdId.ifBlank { "Unassigned" }} · Hosts: ${ag.memberCount}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(onClick = { assignBdTarget = ag }) { Text("Assign BD", color = VeloraAqua) }
                            val isSusp = ag.status.uppercase() == "SUSPENDED"
                            TextButton(onClick = { onSetAgencySuspended(ag.id, !isSusp, if (isSusp) "Restored by admin" else "Suspended by admin") }) {
                                Text(if (isSusp) "Restore" else "Suspend", color = if (isSusp) VeloraEmerald else VeloraCrimson)
                            }
                            if (isSuperAdmin) {
                                TextButton(onClick = { transferTarget = ag }) { Text("Transfer Owner", color = VeloraGold) }
                            }
                        }
                    }
                }
            }
        }
    }

    assignBdTarget?.let { ag ->
        var bdUid by remember { mutableStateOf(ag.bdId) }
        AlertDialog(
            onDismissRequest = { assignBdTarget = null },
            title = { Text("Assign BD to ${ag.name}") },
            text = { OutlinedTextField(value = bdUid, onValueChange = { bdUid = it }, label = { Text("BD User ID") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                TextButton(enabled = bdUid.isNotBlank(), onClick = {
                    onAssignBd(ag.id, bdUid.trim())
                    assignBdTarget = null
                }) { Text("Assign") }
            },
            dismissButton = { TextButton(onClick = { assignBdTarget = null }) { Text("Cancel") } }
        )
    }

    transferTarget?.let { ag ->
        var newOwnerUid by remember { mutableStateOf("") }
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { transferTarget = null },
            title = { Text("Transfer Ownership: ${ag.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Super Admin verification required. Updates owner role and records audit trail.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = newOwnerUid, onValueChange = { newOwnerUid = it }, label = { Text("New Owner User ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Reason") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(enabled = newOwnerUid.isNotBlank() && reason.trim().length >= 3, onClick = {
                    onTransferOwner(ag.id, newOwnerUid.trim(), reason.trim())
                    transferTarget = null
                }) { Text("Transfer") }
            },
            dismissButton = { OutlinedButton(onClick = { transferTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AdminBdsOpsSection(
    bds: List<BusinessDeveloper>,
    assignments: List<BDAgencyAssignment>,
    onRegisterBd: (userId: String, country: String, contactInfo: String) -> Unit,
    onUpdateBdStatus: (bdUserId: String, status: String, reason: String) -> Unit,
    onAssignBd: (agencyId: String, bdUserId: String) -> Unit,
    onUnassignBd: (agencyId: String, bdUserId: String) -> Unit
) {
    var uid by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("Global") }
    var contact by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), goldBorder = true) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Appoint Business Developer (BD)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                    OutlinedTextField(value = uid, onValueChange = { uid = it }, label = { Text("User ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = country, onValueChange = { country = it }, label = { Text("Region / Country") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text("Contact Info") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    VeloraGradientButton(
                        text = "Appoint BD",
                        enabled = uid.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            onRegisterBd(uid.trim(), country.trim(), contact.trim())
                            uid = ""
                            contact = ""
                        }
                    )
                }
            }
        }
        if (bds.isEmpty()) {
            item {
                EmptyStatePanel(Icons.Rounded.BusinessCenter, "No BDs Appointed", "Appoint a Business Developer to manage assigned agencies and leads.")
            }
        } else {
            items(bds, key = { it.userId.ifBlank { it.id } }) { bd ->
                val bdAssigns = assignments.filter { it.bdId == bd.userId && it.status == "ACTIVE" }
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${bd.displayName.ifBlank { bd.userId }} (${bd.bdCode})", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            AppStatusBadge(bd.status)
                        }
                        Text("${bd.country} · Assigned: ${bdAssigns.size} · Recruited: ${bd.totalRecruitedAgencies}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        bdAssigns.forEach { a ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("• ${a.agencyName.ifBlank { a.agencyId }}", style = MaterialTheme.typography.bodySmall)
                                TextButton(onClick = { onUnassignBd(a.agencyId, bd.userId) }) { Text("Unassign", color = VeloraCrimson) }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val active = bd.status == "ACTIVE"
                            TextButton(onClick = { onUpdateBdStatus(bd.userId, if (active) "SUSPENDED" else "ACTIVE", if (active) "Suspended by admin" else "Restored by admin") }) {
                                Text(if (active) "Suspend BD" else "Restore BD", color = if (active) VeloraCrimson else VeloraEmerald)
                            }
                        }
                    }
                }
            }
        }
    }
}
