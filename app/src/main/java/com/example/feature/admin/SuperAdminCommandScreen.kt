package com.example.feature.admin

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OnlinePrediction
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Report
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.common.AdminLogic
import com.example.core.common.AdminModule
import com.example.core.common.UserRole
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.RolePillBadge
import com.example.core.designsystem.VeloraBackdrop
import com.example.data.models.AdminNotificationLog
import com.example.data.models.AdminRegistryEntry
import com.example.data.models.Agency
import com.example.data.models.AgencyApplication
import com.example.data.models.BDAgencyAssignment
import com.example.data.models.BusinessDeveloper
import com.example.data.models.CoinPackage
import com.example.data.models.DataExportRecord
import com.example.data.models.ExtendedReport
import com.example.data.models.GiftCatalogItem
import com.example.data.models.GiftTransaction
import com.example.data.models.HostApplication
import com.example.data.models.HostProfile
import com.example.data.models.LiveRoom
import com.example.data.models.PlatformSettings
import com.example.data.models.PromoCampaign
import com.example.data.models.PurchaseRecord
import com.example.data.models.StructuredAuditLog
import com.example.data.models.SuspiciousActivityFlag
import com.example.data.models.UserProfile
import com.example.data.models.VipPackage
import com.example.data.models.WalletTransaction
import com.example.feature.business.AdminEconomySection
import com.example.feature.business.BusinessMetricTile
import com.example.feature.business.SimpleBarChart
import com.example.ui.theme.VeloraAqua
import com.example.ui.theme.VeloraCrimson
import com.example.ui.theme.VeloraEmerald
import com.example.ui.theme.VeloraGlassFillStrong
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraObsidian
import com.example.ui.theme.VeloraRose
import com.example.ui.theme.VeloraViolet

@Composable
fun SuperAdminCommandScreen(
    actorUid: String,
    effectiveRole: UserRole,
    users: List<UserProfile>,
    rooms: List<LiveRoom>,
    hosts: List<HostProfile>,
    hostApps: List<HostApplication>,
    agencies: List<Agency>,
    agencyApps: List<AgencyApplication>,
    bds: List<BusinessDeveloper>,
    bdAssignments: List<BDAgencyAssignment>,
    walletTransactions: List<WalletTransaction>,
    giftTransactions: List<GiftTransaction>,
    purchases: List<PurchaseRecord>,
    suspiciousFlags: List<SuspiciousActivityFlag>,
    reports: List<ExtendedReport>,
    auditLogs: List<StructuredAuditLog>,
    adminRegistry: List<AdminRegistryEntry>,
    platformSettings: PlatformSettings,
    notificationLogs: List<AdminNotificationLog>,
    exportHistory: List<DataExportRecord>,
    coinPackages: List<CoinPackage>,
    gifts: List<GiftCatalogItem>,
    vipPackages: List<VipPackage>,
    promoCampaigns: List<PromoCampaign>,
    onTouchSession: () -> Unit,
    onLockSession: () -> Unit,
    onBack: () -> Unit,
    onAssignRole: (String, String, String) -> Unit,
    onUserAction: (String, String, String) -> Unit,
    onCloseRoom: (String, String) -> Unit,
    onUpdateReport: (String, String, String, String) -> Unit,
    onReviewHostApp: (String, String, String) -> Unit,
    onReassignHostAgency: (String, String, String) -> Unit,
    onReviewAgencyApp: (String, String, String) -> Unit,
    onSetAgencySuspended: (String, Boolean, String) -> Unit,
    onAssignBd: (String, String) -> Unit,
    onUnassignBd: (String, String) -> Unit,
    onRegisterBd: (String, String, String) -> Unit,
    onUpdateBdStatus: (String, String, String) -> Unit,
    onTransferAgencyOwner: (String, String, String) -> Unit,
    onReverseTransaction: (String, String) -> Unit,
    onResolveFlag: (String, String) -> Unit,
    onBroadcastNotification: (String, String, String, String, String, List<String>) -> Unit,
    onSavePlatformSettings: (PlatformSettings) -> Unit,
    onLogDataExport: (String, Int) -> Unit,
    onSaveCoinPackage: (CoinPackage) -> Unit,
    onToggleCoinPackage: (String, Boolean) -> Unit,
    onSaveGift: (GiftCatalogItem) -> Unit,
    onToggleGift: (String, Boolean) -> Unit,
    onDeleteGift: (String) -> Unit,
    onSaveVipPackage: (VipPackage) -> Unit,
    onSavePromo: (PromoCampaign) -> Unit,
    onAdjustWallet: (String, Long, String, Boolean) -> Unit,
    onTransferPromo: (String, String, Long, String) -> Unit,
    onReconcileWallet: (String) -> Unit
) {
    val allowedModules = remember(effectiveRole) {
        AdminModule.entries.filter { it in AdminLogic.allowedModulesFor(effectiveRole) }
    }
    var selectedModule by remember(allowedModules) {
        mutableStateOf(allowedModules.firstOrNull() ?: AdminModule.DASHBOARD)
    }
    val isSuperAdmin = effectiveRole == UserRole.SUPER_ADMIN

    val stats = remember(users, hosts, agencies, bds, rooms, giftTransactions, walletTransactions, hostApps, agencyApps, reports) {
        AdminLogic.computeDashboardStats(
            users = users, hosts = hosts, agencies = agencies, bds = bds,
            rooms = rooms, giftTransactions = giftTransactions, walletTransactions = walletTransactions,
            hostApps = hostApps, agencyApps = agencyApps, reports = reports
        )
    }
    val economyBreakdown = remember(purchases, walletTransactions, giftTransactions) {
        AdminLogic.computeEconomyBreakdown(purchases, walletTransactions, giftTransactions)
    }

    VeloraBackdrop {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            val useSidebar = maxWidth >= 720.dp
            Row(modifier = Modifier.fillMaxSize()) {
                if (useSidebar) {
                    Surface(
                        color = VeloraGlassFillStrong,
                        modifier = Modifier.width(188.dp).fillMaxHeight()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "COMMAND CENTER",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = VeloraGold,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp)
                            )
                            allowedModules.forEach { mod ->
                                val active = selectedModule == mod
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (active) VeloraViolet.copy(alpha = 0.28f) else Color.Transparent)
                                        .clickable {
                                            onTouchSession()
                                            selectedModule = mod
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = mod.label,
                                        color = if (active) VeloraGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("super_admin_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.admin_portal_title),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = selectedModule.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = VeloraGold
                            )
                        }
                        RolePillBadge(effectiveRole.label, if (isSuperAdmin) VeloraGold else VeloraViolet)
                        IconButton(
                            onClick = onLockSession,
                            modifier = Modifier.testTag("super_admin_lock_button")
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = "Lock Admin Session", tint = VeloraGold)
                        }
                    }

                    // Compact horizontal navigation tabs
                    if (!useSidebar) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            allowedModules.forEach { mod ->
                                FilterChip(
                                    selected = selectedModule == mod,
                                    onClick = {
                                        onTouchSession()
                                        selectedModule = mod
                                    },
                                    label = { Text(mod.label) }
                                )
                            }
                        }
                    }

                    // Module body
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        when (selectedModule) {
                            AdminModule.DASHBOARD -> SuperAdminDashboardTab(
                                stats = stats,
                                users = users,
                                onNavigate = { mod ->
                                    if (mod in allowedModules) {
                                        onTouchSession()
                                        selectedModule = mod
                                    }
                                }
                            )
                            AdminModule.USERS -> AdminUsersSection(users, effectiveRole, onUserAction)
                            AdminModule.ROLES -> AdminRolesSection(users, adminRegistry, actorUid, effectiveRole, onAssignRole)
                            AdminModule.ROOMS -> AdminRoomsSection(rooms, onCloseRoom)
                            AdminModule.HOSTS -> AdminHostsOpsSection(hosts, hostApps, onReviewHostApp, onReassignHostAgency, onUserAction)
                            AdminModule.AGENCIES -> AdminAgenciesOpsSection(isSuperAdmin, agencies, agencyApps, onReviewAgencyApp, onSetAgencySuspended, onAssignBd, onTransferAgencyOwner)
                            AdminModule.BDS -> AdminBdsOpsSection(bds, bdAssignments, onRegisterBd, onUpdateBdStatus, onAssignBd, onUnassignBd)
                            AdminModule.FINANCE -> AdminFinanceSection(effectiveRole, walletTransactions, purchases, suspiciousFlags, onReverseTransaction, onResolveFlag)
                            AdminModule.GIFTS, AdminModule.VIP -> AdminEconomySection(
                                isSuperAdmin = isSuperAdmin,
                                coinPackages = coinPackages,
                                gifts = gifts,
                                vipPackages = vipPackages,
                                purchases = purchases,
                                allTransactions = walletTransactions,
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
                            AdminModule.MODERATION -> AdminModerationSection(reports, onUpdateReport)
                            AdminModule.NOTIFICATIONS -> AdminNotificationsSection(notificationLogs, onBroadcastNotification)
                            AdminModule.SETTINGS -> AdminSettingsSection(isSuperAdmin, platformSettings, onSavePlatformSettings)
                            AdminModule.ANALYTICS -> AdminAnalyticsSection(users, economyBreakdown)
                            AdminModule.AUDIT -> AdminAuditLogsSection(auditLogs)
                            AdminModule.EXPORTS -> AdminExportsSection(isSuperAdmin, users, agencies, hosts, walletTransactions, reports, exportHistory, onLogDataExport)
                            AdminModule.PERMISSIONS -> AdminPermissionsMatrixSection()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SuperAdminDashboardTab(
    stats: com.example.core.common.SuperAdminDashboardStats,
    users: List<UserProfile>,
    onNavigate: (AdminModule) -> Unit
) {
    val countryChart = remember(users) { AdminLogic.groupUsersByCountry(users) }
    LazyColumn(
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_admin_command_banner_1797806186448),
                    contentDescription = stringResource(R.string.cd_admin_command_banner),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.horizontalGradient(listOf(VeloraObsidian.copy(alpha = 0.92f), VeloraObsidian.copy(alpha = 0.35f))))
                )
                Column(
                    modifier = Modifier.align(Alignment.CenterStart).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("EXECUTIVE OVERVIEW", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = VeloraGold)
                    Text("Platform Telemetry", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                    Text("Live Firestore aggregates across users, stages, economy & moderation.", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BusinessMetricTile("Total Users", stats.totalUsers.toString(), Icons.Rounded.Group, VeloraViolet, Modifier.weight(1f).clickable { onNavigate(AdminModule.USERS) })
                BusinessMetricTile("New Today", stats.newUsersToday.toString(), Icons.Rounded.PersonAdd, VeloraEmerald, Modifier.weight(1f))
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BusinessMetricTile("Active Users", stats.activeUsers.toString(), Icons.Rounded.VerifiedUser, VeloraAqua, Modifier.weight(1f))
                BusinessMetricTile("Online Now", stats.onlineUsers.toString(), Icons.Rounded.OnlinePrediction, VeloraEmerald, Modifier.weight(1f))
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BusinessMetricTile("Total Hosts", stats.totalHosts.toString(), Icons.Rounded.Mic, VeloraGold, Modifier.weight(1f).clickable { onNavigate(AdminModule.HOSTS) })
                BusinessMetricTile("Agencies", stats.totalAgencies.toString(), Icons.Rounded.Apartment, VeloraRose, Modifier.weight(1f).clickable { onNavigate(AdminModule.AGENCIES) })
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BusinessMetricTile("Active BDs", stats.totalBds.toString(), Icons.Rounded.BusinessCenter, VeloraAqua, Modifier.weight(1f).clickable { onNavigate(AdminModule.BDS) })
                BusinessMetricTile("Active Rooms", stats.activeRooms.toString(), Icons.Rounded.GraphicEq, VeloraEmerald, Modifier.weight(1f).clickable { onNavigate(AdminModule.ROOMS) })
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BusinessMetricTile("Gifts Sent", stats.totalGiftsSent.toString(), Icons.Rounded.CardGiftcard, VeloraGold, Modifier.weight(1f).clickable { onNavigate(AdminModule.GIFTS) })
                BusinessMetricTile("Coin Txns", stats.coinTransactionsCount.toString(), Icons.Rounded.AccountBalanceWallet, VeloraViolet, Modifier.weight(1f).clickable { onNavigate(AdminModule.FINANCE) })
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BusinessMetricTile("Pending Apps", stats.pendingApplications.toString(), Icons.Rounded.PendingActions, VeloraGold, Modifier.weight(1f).clickable { onNavigate(AdminModule.HOSTS) })
                BusinessMetricTile("Pending Reports", stats.pendingReports.toString(), Icons.Rounded.Report, VeloraCrimson, Modifier.weight(1f).clickable { onNavigate(AdminModule.MODERATION) })
            }
        }
        item {
            SimpleBarChart(
                title = "Users by Country",
                points = countryChart,
                emptyMessage = "No registered user country distribution available yet."
            )
        }
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.admin_no_private_audio), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
