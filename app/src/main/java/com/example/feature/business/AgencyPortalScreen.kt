package com.example.feature.business

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.common.BusinessMath
import com.example.core.designsystem.EmptyStatePanel
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.RolePillBadge
import com.example.core.designsystem.VeloraBackdrop
import com.example.core.designsystem.VeloraGradientButton
import com.example.data.models.Agency
import com.example.data.models.AgencyApplication
import com.example.data.models.AgencyManager
import com.example.data.models.AgencyMember
import com.example.data.models.AgencyPerformance
import com.example.data.models.BusinessAnnouncement
import com.example.data.models.HostApplication
import com.example.data.models.RecruitmentRecord
import com.example.data.models.UserProfile
import com.example.ui.theme.VeloraAqua
import com.example.ui.theme.VeloraCrimson
import com.example.ui.theme.VeloraEmerald
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraViolet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AgencyPortalScreen(
    profile: UserProfile?,
    ownedAgencies: List<Agency>,
    managedAgencies: List<Agency>,
    myApplications: List<AgencyApplication>,
    members: List<AgencyMember>,
    managers: List<AgencyManager>,
    agencyHostApps: List<HostApplication>,
    agencyPerformance: List<AgencyPerformance>,
    recruitmentRecords: List<RecruitmentRecord>,
    announcements: List<BusinessAnnouncement>,
    onSelectAgencyId: (String) -> Unit,
    onBack: () -> Unit,
    onSubmitAgencyApp: (
        name: String,
        ownerName: String,
        desc: String,
        logoUrl: String,
        region: String,
        country: String,
        contactDetails: String,
        businessInfo: String,
        declarationAccepted: Boolean
    ) -> Unit,
    onRecruitHost: (agencyId: String, targetUid: String, note: String) -> Unit,
    onRemoveMember: (agencyId: String, targetUid: String, reason: String) -> Unit,
    onReviewHostApp: (applicationId: String, decision: String, reason: String) -> Unit,
    onAssignManager: (agencyId: String, targetUid: String) -> Unit,
    onRevokeManager: (agencyId: String, targetUid: String) -> Unit,
    onSendAnnouncement: (agencyId: String, title: String, body: String) -> Unit
) {
    val accessibleAgencies = remember(ownedAgencies, managedAgencies) {
        (ownedAgencies + managedAgencies).distinctBy { it.id }
    }
    var selectedAgencyId by remember(accessibleAgencies) {
        mutableStateOf(accessibleAgencies.firstOrNull()?.id.orEmpty())
    }
    LaunchedEffect(selectedAgencyId) {
        if (selectedAgencyId.isNotBlank()) onSelectAgencyId(selectedAgencyId)
    }
    val activeAgency = accessibleAgencies.firstOrNull { it.id == selectedAgencyId }
    val isOwner = activeAgency != null && activeAgency.ownerId == profile?.userId
    val currentMonthKey = remember { SimpleDateFormat("yyyy-MM", Locale.US).format(Date()) }
    val summary = remember(members, agencyHostApps, agencyPerformance, currentMonthKey) {
        BusinessMath.computeAgencySummary(members, agencyHostApps, agencyPerformance, currentMonthKey)
    }

    var tab by remember { mutableIntStateOf(if (accessibleAgencies.isNotEmpty()) 0 else 6) }
    var hostSearch by remember { mutableStateOf("") }
    var showRecruitDialog by remember { mutableStateOf(false) }
    var showManagerDialog by remember { mutableStateOf(false) }
    var rejectTarget by remember { mutableStateOf<HostApplication?>(null) }

    // Registration fields
    var regName by remember { mutableStateOf("") }
    var regLogo by remember { mutableStateOf("") }
    var regDesc by remember { mutableStateOf("") }
    var regCountry by remember(profile?.country) { mutableStateOf(profile?.country?.ifBlank { "Global" } ?: "Global") }
    var regRegion by remember { mutableStateOf("Global") }
    var regContact by remember { mutableStateOf("") }
    var regBizInfo by remember { mutableStateOf("") }
    var regDeclaration by remember { mutableStateOf(false) }
    val hasPendingAgencyApp = remember(myApplications, profile?.userId) {
        val uid = profile?.userId.orEmpty()
        uid.isNotBlank() && BusinessMath.hasDuplicatePendingAgencyApplication(myApplications, uid)
    }

    // Announcement fields
    var annTitle by remember { mutableStateOf("") }
    var annBody by remember { mutableStateOf("") }

    VeloraBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp)
        ) {
            PortalTopBar(stringResource(R.string.agency_portal_title), onBack)

            if (accessibleAgencies.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    accessibleAgencies.forEach { ag ->
                        FilterChip(
                            selected = ag.id == selectedAgencyId,
                            onClick = { selectedAgencyId = ag.id },
                            label = { Text(ag.name) }
                        )
                    }
                }
            }

            if (accessibleAgencies.isNotEmpty()) {
                ScrollableTabRow(
                    selectedTabIndex = tab.coerceIn(0, 6),
                    containerColor = Color.Transparent,
                    contentColor = VeloraGold,
                    edgePadding = 0.dp
                ) {
                    listOf("Overview", "Hosts", "Apps (${summary.pendingApplications})", "Managers", "Announce", "Analytics", "Register")
                        .forEachIndexed { idx, label ->
                            Tab(selected = tab == idx, onClick = { tab = idx }, text = { Text(label) })
                        }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (accessibleAgencies.isEmpty() || tab == 6) {
                    item {
                        BusinessHeroBanner(
                            eyebrow = "PARTNER ECOSYSTEM",
                            title = "Register Your Agency",
                            subtitle = "Build a verified talent roster with dedicated host applications, managers, and analytics.",
                            badgeLabel = if (hasPendingAgencyApp) "PENDING" else "OPEN"
                        )
                    }
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Agency Registration Form", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                                if (hasPendingAgencyApp) {
                                    Text("You already have a pending agency registration under review.", style = MaterialTheme.typography.bodySmall, color = VeloraGold)
                                }
                                OutlinedTextField(value = regName, onValueChange = { if (it.length <= 60) regName = it }, label = { Text("Agency Name") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("agency_name_input"))
                                OutlinedTextField(value = regDesc, onValueChange = { if (it.length <= 400) regDesc = it }, label = { Text("Agency Description") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = regLogo, onValueChange = { if (it.length <= 500) regLogo = it }, label = { Text("Logo URL (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = regCountry, onValueChange = { if (it.length <= 60) regCountry = it }, label = { Text("Country") }, singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = regRegion, onValueChange = { if (it.length <= 60) regRegion = it }, label = { Text("Region") }, singleLine = true, modifier = Modifier.weight(1f))
                                }
                                OutlinedTextField(value = regContact, onValueChange = { if (it.length <= 200) regContact = it }, label = { Text("Contact Details (email/phone)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = regBizInfo, onValueChange = { if (it.length <= 300) regBizInfo = it }, label = { Text("Business Info (optional)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(checked = regDeclaration, onCheckedChange = { regDeclaration = it }, modifier = Modifier.testTag("agency_declaration_checkbox"))
                                    Text("I confirm all agency details are accurate and accept partner policies.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                }
                                VeloraGradientButton(
                                    text = "Submit Agency Registration",
                                    enabled = !hasPendingAgencyApp && regDeclaration && regName.trim().length >= 2 && regDesc.trim().length >= 5,
                                    testTag = "agency_submit_button",
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = {
                                        onSubmitAgencyApp(regName, profile?.displayName ?: "Owner", regDesc, regLogo, regRegion, regCountry, regContact, regBizInfo, regDeclaration)
                                        regName = ""; regDesc = ""; regLogo = ""; regContact = ""; regBizInfo = ""
                                    }
                                )
                            }
                        }
                    }
                    if (myApplications.isNotEmpty()) {
                        item { Text("Your Agency Applications", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground) }
                        items(myApplications, key = { it.id }) { app ->
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${app.agencyName} (${app.agencyCode.ifBlank { "Pending ID" }})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                        AppStatusBadge(app.status)
                                    }
                                    Text("${app.country} · ${app.region}", style = MaterialTheme.typography.labelSmall, color = VeloraGold)
                                    if (app.rejectionReason.isNotBlank()) {
                                        Text("Reason: ${app.rejectionReason}", style = MaterialTheme.typography.labelSmall, color = VeloraCrimson)
                                    }
                                }
                            }
                        }
                    }
                    item { BackendSecurityNotice() }
                } else if (activeAgency != null) {
                    when (tab) {
                        0 -> { // Overview
                            item {
                                BusinessHeroBanner(
                                    eyebrow = if (isOwner) "AGENCY OWNER" else "AGENCY MANAGER",
                                    title = activeAgency.name,
                                    subtitle = "ID ${activeAgency.agencyCode.ifBlank { activeAgency.id.take(8) }} · ${activeAgency.country} · ${activeAgency.region}",
                                    badgeLabel = activeAgency.status,
                                    badgeColor = if (activeAgency.status == "ACTIVE") VeloraEmerald else VeloraCrimson
                                )
                            }
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    BusinessMetricTile("Total Hosts", summary.totalHosts.toString(), Icons.Rounded.Groups, VeloraGold, Modifier.weight(1f))
                                    BusinessMetricTile("Active (Mo)", summary.activeHosts.toString(), Icons.Rounded.TrendingUp, VeloraEmerald, Modifier.weight(1f))
                                }
                            }
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    BusinessMetricTile("Pending Apps", summary.pendingApplications.toString(), Icons.Rounded.HourglassTop, VeloraAqua, Modifier.weight(1f))
                                    BusinessMetricTile("Live Hours", String.format(Locale.US, "%.1fh", summary.monthlyLiveHours), Icons.Rounded.Timer, VeloraViolet, Modifier.weight(1f))
                                }
                            }
                            item {
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("Agency Profile", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                        Text(activeAgency.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (activeAgency.contactDetails.isNotBlank()) {
                                            Text("Contact: ${activeAgency.contactDetails}", style = MaterialTheme.typography.labelSmall, color = VeloraGold)
                                        }
                                        if (recruitmentRecords.isNotEmpty()) {
                                            Text("Recorded recruitments: ${recruitmentRecords.size}", style = MaterialTheme.typography.labelSmall, color = VeloraEmerald)
                                        }
                                    }
                                }
                            }
                        }

                        1 -> { // Hosts
                            item {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = hostSearch,
                                        onValueChange = { hostSearch = it },
                                        label = { Text("Search hosts") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedButton(onClick = { showRecruitDialog = true }, modifier = Modifier.testTag("agency_recruit_button")) {
                                        Icon(Icons.Rounded.PersonAdd, contentDescription = null)
                                    }
                                }
                            }
                            val filtered = members.filter {
                                it.status == "ACTIVE" && (hostSearch.isBlank() || it.displayName.contains(hostSearch, true) || it.hostCode.contains(hostSearch, true))
                            }
                            if (filtered.isEmpty()) {
                                item { EmptyStatePanel(Icons.Rounded.Groups, "No Active Hosts", "Recruit hosts by UID or approve incoming host applications.") }
                            } else items(filtered, key = { it.id }) { m ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(m.displayName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                            Text("${m.hostCode.ifBlank { m.memberRole }} · ${m.liveMinutesThisMonth} min · ${m.giftsThisMonth} gifts", style = MaterialTheme.typography.labelSmall, color = VeloraGold)
                                        }
                                        IconButton(onClick = { onRemoveMember(activeAgency.id, m.userId, "Removed by agency leadership") }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove host", tint = VeloraCrimson)
                                        }
                                    }
                                }
                            }
                        }

                        2 -> { // Apps
                            if (agencyHostApps.isEmpty()) {
                                item { EmptyStatePanel(Icons.Rounded.Apartment, "No Applications", "Host applications targeting your agency appear here.") }
                            } else items(agencyHostApps, key = { it.id }) { app ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(app.displayName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                                Text("${app.preferredCategory} · ${app.country}", style = MaterialTheme.typography.labelSmall, color = VeloraGold)
                                            }
                                            AppStatusBadge(app.status)
                                        }
                                        Text(app.experience, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                                        if (app.status in BusinessMath.ACTIVE_APP_STATUSES) {
                                            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                                TextButton(onClick = { onReviewHostApp(app.id, "UNDER_REVIEW", "") }) { Text("Review", color = VeloraAqua) }
                                                IconButton(onClick = { onReviewHostApp(app.id, "APPROVED", "") }) { Icon(Icons.Rounded.Check, contentDescription = "Approve", tint = VeloraEmerald) }
                                                IconButton(onClick = { rejectTarget = app }) { Icon(Icons.Rounded.Close, contentDescription = "Reject", tint = VeloraCrimson) }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        3 -> { // Managers
                            item {
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = VeloraGold)
                                        Text(
                                            if (isOwner) "Owners can assign/revoke managers. Managers cannot transfer ownership, edit platform finance, or access other agencies."
                                            else "Manager view (read-only). Only the Agency Owner or Admin can assign or revoke managers.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            if (isOwner) {
                                item {
                                    VeloraGradientButton(
                                        text = "Assign Agency Manager",
                                        icon = Icons.Rounded.Add,
                                        testTag = "agency_assign_manager_button",
                                        onClick = { showManagerDialog = true },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            if (managers.isEmpty()) {
                                item { EmptyStatePanel(Icons.Rounded.Shield, "No Managers Assigned", "Delegate host recruiting and application reviews to trusted managers.") }
                            } else items(managers, key = { it.id }) { mgr ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(mgr.displayName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                            Text(mgr.permissions.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = VeloraAqua)
                                        }
                                        RolePillBadge(mgr.status, accent = if (mgr.status == "ACTIVE") VeloraEmerald else VeloraCrimson)
                                        if (isOwner && mgr.status == "ACTIVE") {
                                            IconButton(onClick = { onRevokeManager(activeAgency.id, mgr.userId) }) {
                                                Icon(Icons.Rounded.Close, contentDescription = "Revoke manager", tint = VeloraCrimson)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        4 -> { // Announcements
                            item {
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("Broadcast to Agency Hosts", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                        OutlinedTextField(value = annTitle, onValueChange = { if (it.length <= 100) annTitle = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                        OutlinedTextField(value = annBody, onValueChange = { if (it.length <= 500) annBody = it }, label = { Text("Message") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                                        VeloraGradientButton(
                                            text = "Send Announcement",
                                            enabled = annTitle.isNotBlank() && annBody.isNotBlank(),
                                            modifier = Modifier.fillMaxWidth(),
                                            onClick = {
                                                onSendAnnouncement(activeAgency.id, annTitle, annBody)
                                                annTitle = ""; annBody = ""
                                            }
                                        )
                                    }
                                }
                            }
                            val scoped = announcements.filter { it.targetAgencyId == activeAgency.id || it.audienceType == "ALL_AGENCIES" }
                            items(scoped, key = { it.id }) { ann ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(ann.title, style = MaterialTheme.typography.titleSmall, color = VeloraGold)
                                        Text(ann.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }

                        5 -> { // Analytics
                            item {
                                SimpleBarChart(
                                    title = "Monthly Gift Coins",
                                    points = agencyPerformance.takeLast(6).map { it.periodKey.takeLast(5) to it.totalGiftCoins.toFloat() },
                                    emptyMessage = "No agency performance data recorded yet. Real monthly metrics appear once live sessions are logged."
                                )
                            }
                            item {
                                SimpleBarChart(
                                    title = "Monthly Live Minutes",
                                    points = agencyPerformance.takeLast(6).map { it.periodKey.takeLast(5) to it.totalLiveMinutes.toFloat() },
                                    emptyMessage = "No monthly live hours recorded yet.",
                                    accentStart = VeloraAqua,
                                    accentEnd = VeloraViolet
                                )
                            }
                        }
                    }
                    item { BackendSecurityNotice() }
                }
            }
        }
    }

    if (showRecruitDialog && activeAgency != null) {
        var uid by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showRecruitDialog = false },
            title = { Text("Recruit Host") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = uid, onValueChange = { uid = it }, label = { Text("Target User UID") }, singleLine = true)
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note (optional)") }, maxLines = 2)
                }
            },
            confirmButton = {
                TextButton(enabled = uid.isNotBlank(), onClick = { onRecruitHost(activeAgency.id, uid, note); showRecruitDialog = false }) { Text("Recruit") }
            },
            dismissButton = { TextButton(onClick = { showRecruitDialog = false }) { Text("Cancel") } }
        )
    }

    if (showManagerDialog && activeAgency != null) {
        var uid by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showManagerDialog = false },
            title = { Text("Assign Manager") },
            text = {
                OutlinedTextField(value = uid, onValueChange = { uid = it }, label = { Text("Member User UID") }, singleLine = true)
            },
            confirmButton = {
                TextButton(enabled = uid.isNotBlank(), onClick = { onAssignManager(activeAgency.id, uid); showManagerDialog = false }) { Text("Assign") }
            },
            dismissButton = { TextButton(onClick = { showManagerDialog = false }) { Text("Cancel") } }
        )
    }

    rejectTarget?.let { target ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { rejectTarget = null },
            title = { Text("Reject ${target.displayName}") },
            text = {
                OutlinedTextField(value = reason, onValueChange = { if (it.length <= 240) reason = it }, label = { Text("Rejection reason") }, maxLines = 3)
            },
            confirmButton = {
                TextButton(onClick = { onReviewHostApp(target.id, "REJECTED", reason); rejectTarget = null }) { Text("Reject", color = VeloraCrimson) }
            },
            dismissButton = { TextButton(onClick = { rejectTarget = null }) { Text("Cancel") } }
        )
    }
}
