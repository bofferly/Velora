package com.example.feature.business

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.core.common.BusinessMath
import com.example.core.designsystem.EmptyStatePanel
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.VeloraGradientButton
import com.example.data.models.Agency
import com.example.data.models.AgencyApplication
import com.example.data.models.BDAgencyAssignment
import com.example.data.models.BusinessAuditLog
import com.example.data.models.BusinessDeveloper
import com.example.data.models.HostApplication
import com.example.ui.theme.VeloraAqua
import com.example.ui.theme.VeloraCrimson
import com.example.ui.theme.VeloraEmerald
import com.example.ui.theme.VeloraGold

@Composable
fun AdminBusinessSection(
    hostApps: List<HostApplication>,
    agencyApps: List<AgencyApplication>,
    agencies: List<Agency>,
    bds: List<BusinessDeveloper>,
    bdAssignments: List<BDAgencyAssignment>,
    auditLogs: List<BusinessAuditLog>,
    onReviewHost: (applicationId: String, decision: String, reason: String) -> Unit,
    onReviewAgency: (applicationId: String, decision: String, reason: String) -> Unit,
    onRegisterBd: (targetUid: String, country: String, contactInfo: String) -> Unit,
    onAssignBd: (agencyId: String, bdUserId: String) -> Unit,
    onSetAgencySuspended: (agencyId: String, suspend: Boolean, reason: String) -> Unit,
    onRestoreAccount: (targetUid: String, agencyId: String) -> Unit,
    onSendAnnouncement: (audienceType: String, targetAgencyId: String, title: String, body: String) -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) }
    val subTabs = listOf("Hosts", "Agencies", "BDs", "Assign BD", "Control", "Announce", "Audit Log")

    var rejectHostTarget by remember { mutableStateOf<HostApplication?>(null) }
    var rejectAgencyTarget by remember { mutableStateOf<AgencyApplication?>(null) }
    var showAddBdDialog by remember { mutableStateOf(false) }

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
                0 -> { // Host Apps
                    if (hostApps.isEmpty()) {
                        item { EmptyStatePanel(Icons.Rounded.Mic, "No Host Applications", "All host applications appear here for review.") }
                    } else items(hostApps, key = { it.id }) { app ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(app.displayName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                                        Text("${app.preferredCategory} · ${app.country} · ${app.agencyName.ifBlank { "Independent" }}", style = MaterialTheme.typography.labelSmall, color = VeloraGold)
                                    }
                                    AppStatusBadge(app.status)
                                }
                                Text(app.experience, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                                if (app.status in BusinessMath.ACTIVE_APP_STATUSES) {
                                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                        TextButton(onClick = { onReviewHost(app.id, "UNDER_REVIEW", "") }) { Text("Under Review", color = VeloraAqua) }
                                        IconButton(onClick = { onReviewHost(app.id, "APPROVED", "") }) { Icon(Icons.Rounded.Check, contentDescription = "Approve host", tint = VeloraEmerald) }
                                        IconButton(onClick = { rejectHostTarget = app }) { Icon(Icons.Rounded.Close, contentDescription = "Reject host", tint = VeloraCrimson) }
                                    }
                                } else if (app.status == "APPROVED") {
                                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                        TextButton(onClick = { onReviewHost(app.id, "SUSPENDED", "Suspended by admin") }) { Text("Suspend", color = VeloraCrimson) }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> { // Agency Apps & Active Agencies
                    if (agencyApps.isEmpty() && agencies.isEmpty()) {
                        item { EmptyStatePanel(Icons.Rounded.Apartment, "No Agencies Yet", "Agency registrations and approved partners appear here.") }
                    } else {
                        items(agencyApps, key = { "app_${it.id}" }) { app ->
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(app.agencyName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                                            Text("${app.agencyCode.ifBlank { "Pending ID" }} · ${app.country}", style = MaterialTheme.typography.labelSmall, color = VeloraGold)
                                        }
                                        AppStatusBadge(app.status)
                                    }
                                    if (app.recommendedByBdId.isNotBlank()) {
                                        Text("Lead by BD: ${app.recommendedByBdId.take(10)}", style = MaterialTheme.typography.labelSmall, color = VeloraAqua)
                                    }
                                    if (app.status in BusinessMath.ACTIVE_APP_STATUSES) {
                                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                            TextButton(onClick = { onReviewAgency(app.id, "UNDER_REVIEW", "") }) { Text("Review", color = VeloraAqua) }
                                            IconButton(onClick = { onReviewAgency(app.id, "APPROVED", "") }) { Icon(Icons.Rounded.Check, contentDescription = "Approve agency", tint = VeloraEmerald) }
                                            IconButton(onClick = { rejectAgencyTarget = app }) { Icon(Icons.Rounded.Close, contentDescription = "Reject agency", tint = VeloraCrimson) }
                                        }
                                    }
                                }
                            }
                        }
                        items(agencies, key = { "ag_${it.id}" }) { ag ->
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ag.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                        Text("${ag.agencyCode.ifBlank { ag.id.take(8) }} · ${ag.memberCount} hosts · ${ag.status}", style = MaterialTheme.typography.labelSmall, color = VeloraGold)
                                    }
                                    val isSuspended = ag.status == "SUSPENDED"
                                    OutlinedButton(onClick = { onSetAgencySuspended(ag.id, !isSuspended, if (isSuspended) "Restored" else "Policy review") }) {
                                        Text(if (isSuspended) "Restore" else "Suspend")
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> { // BDs
                    item {
                        VeloraGradientButton(
                            text = "Appoint Business Developer",
                            icon = Icons.Rounded.Add,
                            onClick = { showAddBdDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (bds.isEmpty()) {
                        item { EmptyStatePanel(Icons.Rounded.BusinessCenter, "No BDs Yet", "Appoint verified partners to onboard and manage agencies.") }
                    } else items(bds, key = { it.id }) { bd ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${bd.displayName} (${bd.bdCode})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text("${bd.country} · ${bd.assignedAgenciesCount} agencies", style = MaterialTheme.typography.labelSmall, color = VeloraGold)
                                }
                                AppStatusBadge(bd.status)
                            }
                        }
                    }
                }

                3 -> { // Assign BD
                    item {
                        var agId by remember { mutableStateOf(agencies.firstOrNull()?.id.orEmpty()) }
                        var bdUid by remember { mutableStateOf(bds.firstOrNull()?.userId.orEmpty()) }
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Assign BD to Agency", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                OutlinedTextField(value = agId, onValueChange = { agId = it }, label = { Text("Agency ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = bdUid, onValueChange = { bdUid = it }, label = { Text("BD User UID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                VeloraGradientButton(
                                    text = "Assign BD",
                                    enabled = agId.isNotBlank() && bdUid.isNotBlank(),
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { onAssignBd(agId, bdUid) }
                                )
                            }
                        }
                    }
                    items(bdAssignments, key = { it.id }) { a ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("${a.bdName.ifBlank { a.bdId.take(8) }} → ${a.agencyName.ifBlank { a.agencyId.take(8) }} (${a.status})", style = MaterialTheme.typography.bodySmall, color = VeloraAqua)
                        }
                    }
                }

                4 -> { // Account Restore & Agency Control
                    item {
                        var targetUid by remember { mutableStateOf("") }
                        var agencyId by remember { mutableStateOf("") }
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Restore, contentDescription = null, tint = VeloraEmerald)
                                    Text("Restore Account / Agency", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                }
                                OutlinedTextField(value = targetUid, onValueChange = { targetUid = it }, label = { Text("User UID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = agencyId, onValueChange = { agencyId = it }, label = { Text("Agency ID (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                VeloraGradientButton(
                                    text = "Restore Access",
                                    enabled = targetUid.isNotBlank(),
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { onRestoreAccount(targetUid, agencyId); targetUid = ""; agencyId = "" }
                                )
                            }
                        }
                    }
                }

                5 -> { // Announcements
                    item {
                        var targetAg by remember { mutableStateOf("") }
                        var title by remember { mutableStateOf("") }
                        var body by remember { mutableStateOf("") }
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Admin Announcement", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                OutlinedTextField(value = targetAg, onValueChange = { targetAg = it }, label = { Text("Target Agency ID (blank = All)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = title, onValueChange = { if (it.length <= 100) title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = body, onValueChange = { if (it.length <= 500) body = it }, label = { Text("Message") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                                VeloraGradientButton(
                                    text = "Publish Announcement",
                                    enabled = title.isNotBlank() && body.isNotBlank(),
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = {
                                        onSendAnnouncement(if (targetAg.isBlank()) "ALL_AGENCIES" else "ADMIN_TO_AGENCY", targetAg, title, body)
                                        title = ""; body = ""
                                    }
                                )
                            }
                        }
                    }
                }

                6 -> { // Audit Logs
                    if (auditLogs.isEmpty()) {
                        item { EmptyStatePanel(Icons.Rounded.History, "No Audit Logs", "Server-side business actions are recorded here immutably.") }
                    } else items(auditLogs, key = { it.id }) { log ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(log.action, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = VeloraGold)
                                    Text(log.actorRole, style = MaterialTheme.typography.labelSmall, color = VeloraAqua)
                                }
                                Text(log.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            item { BackendSecurityNotice() }
        }
    }

    rejectHostTarget?.let { target ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { rejectHostTarget = null },
            title = { Text("Reject Host: ${target.displayName}") },
            text = { OutlinedTextField(value = reason, onValueChange = { if (it.length <= 240) reason = it }, label = { Text("Rejection Reason") }, maxLines = 3) },
            confirmButton = { TextButton(onClick = { onReviewHost(target.id, "REJECTED", reason); rejectHostTarget = null }) { Text("Reject", color = VeloraCrimson) } },
            dismissButton = { TextButton(onClick = { rejectHostTarget = null }) { Text("Cancel") } }
        )
    }

    rejectAgencyTarget?.let { target ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { rejectAgencyTarget = null },
            title = { Text("Reject Agency: ${target.agencyName}") },
            text = { OutlinedTextField(value = reason, onValueChange = { if (it.length <= 240) reason = it }, label = { Text("Rejection Reason") }, maxLines = 3) },
            confirmButton = { TextButton(onClick = { onReviewAgency(target.id, "REJECTED", reason); rejectAgencyTarget = null }) { Text("Reject", color = VeloraCrimson) } },
            dismissButton = { TextButton(onClick = { rejectAgencyTarget = null }) { Text("Cancel") } }
        )
    }

    if (showAddBdDialog) {
        var uid by remember { mutableStateOf("") }
        var country by remember { mutableStateOf("Global") }
        var contact by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddBdDialog = false },
            title = { Text("Appoint Business Developer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = uid, onValueChange = { uid = it }, label = { Text("User UID") }, singleLine = true)
                    OutlinedTextField(value = country, onValueChange = { country = it }, label = { Text("Country") }, singleLine = true)
                    OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text("Contact Info") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(enabled = uid.isNotBlank(), onClick = { onRegisterBd(uid, country, contact); showAddBdDialog = false }) { Text("Appoint") }
            },
            dismissButton = { TextButton(onClick = { showAddBdDialog = false }) { Text("Cancel") } }
        )
    }
}
