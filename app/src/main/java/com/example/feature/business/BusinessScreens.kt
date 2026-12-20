package com.example.feature.business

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
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.designsystem.EmptyStatePanel
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.RolePillBadge
import com.example.core.designsystem.VeloraBackdrop
import com.example.core.designsystem.VeloraGradientButton
import com.example.data.models.AdminAuditLog
import com.example.data.models.Agency
import com.example.data.models.AgencyApplication
import com.example.data.models.BDAgencyAssignment
import com.example.data.models.BlockedUser
import com.example.data.models.BusinessAuditLog
import com.example.data.models.BusinessDeveloper
import com.example.data.models.CoinPackage
import com.example.data.models.GiftCatalogItem
import com.example.data.models.HostApplication
import com.example.data.models.LiveRoom
import com.example.data.models.ModerationReport
import com.example.data.models.PromoCampaign
import com.example.data.models.PurchaseRecord
import com.example.data.models.SuspiciousActivityFlag
import com.example.data.models.UserProfile
import com.example.data.models.VipPackage
import com.example.data.models.WalletTransaction
import com.example.ui.theme.VeloraAqua
import com.example.ui.theme.VeloraCrimson
import com.example.ui.theme.VeloraEmerald
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraViolet

@Composable
private fun BusinessTopBar(title: String, onBack: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back), tint = MaterialTheme.colorScheme.onBackground)
        }
        Text(title, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
    }
}

@Composable
fun HostCenterScreen(
    profile: UserProfile?,
    applications: List<HostApplication>,
    onBack: () -> Unit,
    onSubmit: (displayName: String, experience: String, category: String, schedule: String, agencyId: String) -> Unit
) {
    var experience by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Music") }
    var schedule by remember { mutableStateOf("") }
    var agencyId by remember { mutableStateOf("") }

    VeloraBackdrop {
        LazyColumn(
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { BusinessTopBar(stringResource(R.string.profile_host_center), onBack) }
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), goldBorder = true) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        RolePillBadge(if (profile?.hostApproved == true) "Verified Host" else "Not Yet Host", accent = if (profile?.hostApproved == true) VeloraEmerald else VeloraGold)
                        Text("Apply to host official live stages, manage speakers, and track monthly performance.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (profile?.hostApproved != true) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Submit Host Application", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            OutlinedTextField(value = experience, onValueChange = { if (it.length <= 500) experience = it }, label = { Text("Hosting Experience") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = category, onValueChange = { if (it.length <= 40) category = it }, label = { Text("Preferred Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = schedule, onValueChange = { if (it.length <= 160) schedule = it }, label = { Text("Weekly Schedule (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = agencyId, onValueChange = { if (it.length <= 128) agencyId = it }, label = { Text("Agency ID (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            VeloraGradientButton(
                                text = stringResource(R.string.action_submit),
                                enabled = experience.trim().length >= 5,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    onSubmit(profile?.displayName ?: "Applicant", experience, category, schedule, agencyId)
                                    experience = ""
                                }
                            )
                        }
                    }
                }
            }
            if (applications.isNotEmpty()) {
                item { Text("Your Applications", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground) }
                items(applications, key = { it.id }) { app ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.preferredCategory, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text(app.experience, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                            }
                            RolePillBadge(app.status, accent = when (app.status) { "APPROVED" -> VeloraEmerald; "REJECTED" -> VeloraCrimson; else -> VeloraGold })
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AgencyCenterScreen(
    ownedAgencies: List<Agency>,
    applications: List<AgencyApplication>,
    onBack: () -> Unit,
    onSubmitApplication: (name: String, desc: String, region: String, note: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var region by remember { mutableStateOf("Global") }
    var note by remember { mutableStateOf("") }

    VeloraBackdrop {
        LazyColumn(
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { BusinessTopBar(stringResource(R.string.profile_agency_center), onBack) }
            if (ownedAgencies.isNotEmpty()) {
                item { Text("Your Agencies", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground) }
                items(ownedAgencies, key = { it.id }) { ag ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), goldBorder = true) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(ag.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                RolePillBadge(ag.status, accent = VeloraEmerald)
                            }
                            Text("${ag.region} · ${ag.memberCount} hosts", style = MaterialTheme.typography.labelSmall, color = VeloraGold)
                            Text(ag.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Register New Agency", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        OutlinedTextField(value = name, onValueChange = { if (it.length <= 60) name = it }, label = { Text("Agency Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = desc, onValueChange = { if (it.length <= 400) desc = it }, label = { Text("Description") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = region, onValueChange = { if (it.length <= 60) region = it }, label = { Text("Region") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = note, onValueChange = { if (it.length <= 200) note = it }, label = { Text("Contact Note (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        VeloraGradientButton(
                            text = stringResource(R.string.action_submit),
                            enabled = name.trim().length >= 2 && desc.trim().length >= 5,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                onSubmitApplication(name, desc, region, note)
                                name = ""; desc = ""; note = ""
                            }
                        )
                    }
                }
            }
            if (applications.isNotEmpty()) {
                item { Text("Pending & Past Applications", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground) }
                items(applications, key = { it.id }) { app ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.agencyName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text(app.region, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            RolePillBadge(app.status, accent = VeloraGold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BdCenterScreen(assignedAgencies: List<Agency>, onBack: () -> Unit) {
    VeloraBackdrop {
        LazyColumn(
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { BusinessTopBar(stringResource(R.string.profile_bd_center), onBack) }
            if (assignedAgencies.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Rounded.BusinessCenter,
                        title = "No Assigned Agencies",
                        subtitle = "Business Developers only view agencies explicitly assigned to them by Administrators."
                    )
                }
            } else {
                items(assignedAgencies, key = { it.id }) { ag ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(ag.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("${ag.region} · ${ag.memberCount} hosts · ${ag.status}", style = MaterialTheme.typography.bodySmall, color = VeloraGold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminConsoleScreen(
    isSuperAdmin: Boolean,
    hostApps: List<HostApplication>,
    agencyApps: List<AgencyApplication>,
    reports: List<ModerationReport>,
    liveRooms: List<LiveRoom>,
    auditLogs: List<AdminAuditLog>,
    coinPackages: List<CoinPackage>,
    gifts: List<GiftCatalogItem>,
    vipPackages: List<VipPackage>,
    purchases: List<PurchaseRecord>,
    allTransactions: List<WalletTransaction>,
    promoCampaigns: List<PromoCampaign>,
    suspiciousFlags: List<SuspiciousActivityFlag>,
    onBack: () -> Unit,
    onReviewHost: (HostApplication, Boolean) -> Unit,
    onReviewAgency: (AgencyApplication, Boolean) -> Unit,
    onResolveReport: (String, String) -> Unit,
    onCloseRoom: (String, String) -> Unit,
    onSaveCoinPackage: (CoinPackage) -> Unit,
    onToggleCoinPackage: (String, Boolean) -> Unit,
    onSaveGift: (GiftCatalogItem) -> Unit,
    onToggleGift: (String, Boolean) -> Unit,
    onDeleteGift: (String) -> Unit,
    onSaveVipPackage: (VipPackage) -> Unit,
    onSavePromo: (PromoCampaign) -> Unit,
    onResolveFlag: (String, String) -> Unit,
    onAdjustWallet: (targetUid: String, amount: Long, reason: String, isCredit: Boolean) -> Unit,
    onTransferPromo: (targetUid: String, campaignId: String, amount: Long, reason: String) -> Unit,
    onReconcileWallet: (targetUid: String) -> Unit,
    allAgencies: List<Agency> = emptyList(),
    allBds: List<BusinessDeveloper> = emptyList(),
    allBdAssignments: List<BDAgencyAssignment> = emptyList(),
    businessAuditLogs: List<BusinessAuditLog> = emptyList(),
    onReviewHostViaBackend: (applicationId: String, decision: String, reason: String) -> Unit = { _, _, _ -> },
    onReviewAgencyViaBackend: (applicationId: String, decision: String, reason: String) -> Unit = { _, _, _ -> },
    onRegisterBd: (targetUid: String, country: String, contactInfo: String) -> Unit = { _, _, _ -> },
    onAssignBd: (agencyId: String, bdUserId: String) -> Unit = { _, _ -> },
    onSetAgencySuspended: (agencyId: String, suspend: Boolean, reason: String) -> Unit = { _, _, _ -> },
    onRestoreAccount: (targetUid: String, agencyId: String) -> Unit = { _, _ -> },
    onSendBusinessAnnouncement: (audienceType: String, targetAgencyId: String, title: String, body: String) -> Unit = { _, _, _, _ -> }
) {
    var tab by remember { mutableIntStateOf(0) }
    VeloraBackdrop {
        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp)) {
            BusinessTopBar(stringResource(R.string.profile_admin_console), onBack)
            ScrollableTabRow(selectedTabIndex = tab, containerColor = Color.Transparent, contentColor = VeloraGold, edgePadding = 0.dp) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Hosts (${hostApps.count { it.status == "PENDING" }})") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Agencies") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Reports") })
                Tab(selected = tab == 3, onClick = { tab = 3 }, text = { Text("Rooms") })
                Tab(selected = tab == 4, onClick = { tab = 4 }, text = { Text("Economy") })
                Tab(selected = tab == 5, onClick = { tab = 5 }, text = { Text("Business") })
            }
            if (tab == 4) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    AdminEconomySection(
                        isSuperAdmin = isSuperAdmin,
                        coinPackages = coinPackages,
                        gifts = gifts,
                        vipPackages = vipPackages,
                        purchases = purchases,
                        allTransactions = allTransactions,
                        promoCampaigns = promoCampaigns,
                        suspiciousFlags = suspiciousFlags,
                        onSaveCoinPackage = onSaveCoinPackage,
                        onToggleCoinPackage = onToggleCoinPackage,
                        onSaveGift = onSaveGift,
                        onToggleGift = onToggleGift,
                        onDeleteGift = onDeleteGift,
                        onSaveVipPackage = onSaveVipPackage,
                        onSavePromo = onSavePromo,
                        onResolveFlag = onResolveFlag,
                        onAdjustWallet = onAdjustWallet,
                        onTransferPromo = onTransferPromo,
                        onReconcileWallet = onReconcileWallet
                    )
                }
            } else if (tab == 5) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    AdminBusinessSection(
                        hostApps = hostApps,
                        agencyApps = agencyApps,
                        agencies = allAgencies,
                        bds = allBds,
                        bdAssignments = allBdAssignments,
                        auditLogs = businessAuditLogs,
                        onReviewHost = onReviewHostViaBackend,
                        onReviewAgency = onReviewAgencyViaBackend,
                        onRegisterBd = onRegisterBd,
                        onAssignBd = onAssignBd,
                        onSetAgencySuspended = onSetAgencySuspended,
                        onRestoreAccount = onRestoreAccount,
                        onSendAnnouncement = onSendBusinessAnnouncement
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(top = 14.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (tab) {
                        0 -> if (hostApps.isEmpty()) {
                            item { EmptyStatePanel(Icons.Rounded.Mic, "No Host Apps", "Pending host applications appear here.") }
                        } else items(hostApps, key = { it.id }) { app ->
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(app.displayName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                        Text("${app.preferredCategory} · ${app.status}", style = MaterialTheme.typography.labelSmall, color = VeloraGold)
                                    }
                                    if (app.status == "PENDING") {
                                        IconButton(onClick = { onReviewHost(app, true) }) { Icon(Icons.Rounded.Check, contentDescription = "Approve", tint = VeloraEmerald) }
                                        IconButton(onClick = { onReviewHost(app, false) }) { Icon(Icons.Rounded.Close, contentDescription = "Reject", tint = VeloraCrimson) }
                                    }
                                }
                            }
                        }
                        1 -> if (agencyApps.isEmpty()) {
                            item { EmptyStatePanel(Icons.Rounded.Apartment, "No Agency Apps", "Pending agency registrations appear here.") }
                        } else items(agencyApps, key = { it.id }) { app ->
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(app.agencyName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                        Text("${app.region} · ${app.status}", style = MaterialTheme.typography.labelSmall, color = VeloraGold)
                                    }
                                    if (app.status == "PENDING") {
                                        IconButton(onClick = { onReviewAgency(app, true) }) { Icon(Icons.Rounded.Check, contentDescription = "Approve", tint = VeloraEmerald) }
                                        IconButton(onClick = { onReviewAgency(app, false) }) { Icon(Icons.Rounded.Close, contentDescription = "Reject", tint = VeloraCrimson) }
                                    }
                                }
                            }
                        }
                        2 -> if (reports.isEmpty()) {
                            item { EmptyStatePanel(Icons.Rounded.AdminPanelSettings, "No Reports", "Submitted safety reports appear here.") }
                        } else items(reports, key = { it.id }) { rep ->
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${rep.targetType}: ${rep.reason}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                        Text("Status: ${rep.status}", style = MaterialTheme.typography.labelSmall, color = VeloraAqua)
                                    }
                                    if (rep.status == "OPEN") {
                                        IconButton(onClick = { onResolveReport(rep.id, "CLOSED") }) { Icon(Icons.Rounded.Check, contentDescription = "Close report", tint = VeloraEmerald) }
                                    }
                                }
                            }
                        }
                        else -> if (liveRooms.isEmpty() && auditLogs.isEmpty()) {
                            item { EmptyStatePanel(Icons.Rounded.AdminPanelSettings, "All Clear", "Active rooms and audit logs will display here.") }
                        } else {
                            items(liveRooms, key = { "rm_${it.id}" }) { room ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(room.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                            Text("Host: ${room.hostName}", style = MaterialTheme.typography.labelSmall, color = VeloraGold)
                                        }
                                        IconButton(onClick = { onCloseRoom(room.id, room.title) }) {
                                            Icon(Icons.Rounded.PowerSettingsNew, contentDescription = "Close room", tint = VeloraCrimson)
                                        }
                                    }
                                }
                            }
                            items(auditLogs.take(10), key = { "log_${it.id}" }) { log ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text("${log.action}: ${log.summary}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
fun SettingsScreen(
    darkTheme: Boolean,
    notificationsEnabled: Boolean,
    soundEffects: Boolean,
    blockedUsers: List<BlockedUser>,
    onToggleDarkTheme: (Boolean) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onToggleSoundEffects: (Boolean) -> Unit,
    onUnblockUser: (String) -> Unit,
    onBack: () -> Unit
) {
    VeloraBackdrop {
        LazyColumn(
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { BusinessTopBar(stringResource(R.string.profile_settings), onBack) }
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SettingSwitchRow("Luxury Dark Theme", "Deep obsidian & champagne gold", darkTheme, onToggleDarkTheme)
                        SettingSwitchRow("Push Notifications", "Invites, gifts & DM alerts", notificationsEnabled, onToggleNotifications)
                        SettingSwitchRow("Room Sound Effects", "Subtle audio feedback cues", soundEffects, onToggleSoundEffects)
                    }
                }
            }
            item { Text("Blocked Users (${blockedUsers.size})", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground) }
            if (blockedUsers.isEmpty()) {
                item { Text("You have not blocked any users.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                items(blockedUsers, key = { it.id }) { b ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(b.blockedUserName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            androidx.compose.material3.TextButton(onClick = { onUnblockUser(b.id) }) {
                                Text("Unblock", color = VeloraViolet)
                            }
                        }
                    }
                }
            }
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("External Services Status", style = MaterialTheme.typography.titleSmall, color = VeloraGold)
                        Text("• Auth: Google Sign-In active\n• Database: Cloud Firestore Enterprise active\n• LiveKit WebRTC & Cloud Functions: configure URLs in VeloraBackendClient\n• AdMob / FCM / Play Billing: requires production console keys", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
