package com.example.feature.admin

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.common.AdminLogic
import com.example.core.common.EconomyAnalyticsBreakdown
import com.example.core.common.UserRole
import com.example.core.designsystem.EmptyStatePanel
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.RolePillBadge
import com.example.core.designsystem.VeloraGradientButton
import com.example.data.models.AdminNotificationLog
import com.example.data.models.Agency
import com.example.data.models.DataExportRecord
import com.example.data.models.ExtendedReport
import com.example.data.models.HostProfile
import com.example.data.models.PlatformSettings
import com.example.data.models.PurchaseRecord
import com.example.data.models.StructuredAuditLog
import com.example.data.models.SuspiciousActivityFlag
import com.example.data.models.UserProfile
import com.example.data.models.WalletTransaction
import com.example.feature.business.BusinessMetricTile
import com.example.feature.business.SimpleBarChart
import com.example.ui.theme.VeloraAqua
import com.example.ui.theme.VeloraCrimson
import com.example.ui.theme.VeloraEmerald
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraViolet

@Composable
fun AdminFinanceSection(
    actorRole: UserRole,
    transactions: List<WalletTransaction>,
    purchases: List<PurchaseRecord>,
    suspiciousFlags: List<SuspiciousActivityFlag>,
    onReverseTransaction: (txId: String, reason: String) -> Unit,
    onResolveFlag: (flagId: String, status: String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var reverseTarget by remember { mutableStateOf<WalletTransaction?>(null) }

    val filteredTx = remember(transactions, query) {
        val q = query.trim().lowercase()
        transactions.filter { tx ->
            q.isEmpty() || tx.id.lowercase().contains(q) || tx.userId.lowercase().contains(q) || tx.type.lowercase().contains(q)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), goldBorder = true) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = VeloraGold)
                    Text(stringResource(R.string.admin_security_guard), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                label = { Text("Search tx ID, user ID, or type") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("admin_finance_search_input")
            )
        }
        if (suspiciousFlags.isNotEmpty()) {
            item { Text("Suspicious Flags (${suspiciousFlags.size})", fontWeight = FontWeight.SemiBold, color = VeloraCrimson) }
            items(suspiciousFlags, key = { it.id }) { flag ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(flag.category, fontWeight = FontWeight.SemiBold)
                            RolePillBadge(flag.status, if (flag.status == "OPEN") VeloraCrimson else VeloraEmerald)
                        }
                        Text(flag.summary, style = MaterialTheme.typography.bodySmall)
                        if (flag.status == "OPEN") {
                            TextButton(onClick = { onResolveFlag(flag.id, "RESOLVED") }) { Text("Mark Resolved", color = VeloraEmerald) }
                        }
                    }
                }
            }
        }
        item { Text("Verified Purchases (${purchases.size}) · Ledger Entries (${filteredTx.size})", fontWeight = FontWeight.SemiBold) }
        if (filteredTx.isEmpty()) {
            item { EmptyStatePanel(Icons.Rounded.ReceiptLong, "No Transactions", "Wallet transactions appear here as verified purchases and gifts occur.") }
        } else {
            items(filteredTx, key = { it.id }) { tx ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(tx.type, fontWeight = FontWeight.SemiBold)
                            Text("${if (tx.amount >= 0) "+" else ""}${tx.amount} coins", color = if (tx.amount >= 0) VeloraEmerald else VeloraGold, fontWeight = FontWeight.Bold)
                        }
                        Text("TX: ${tx.id} · User: ${tx.userId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Prev ${tx.previousBalance} → New ${tx.newBalance} · ${tx.status}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (AdminLogic.canReverseTransaction(actorRole, tx.type)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = { reverseTarget = tx }) { Text("Compensating Reversal", color = VeloraCrimson) }
                            }
                        }
                    }
                }
            }
        }
    }

    reverseTarget?.let { tx ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reverseTarget = null },
            title = { Text("Create Compensating Reversal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Original entry ${tx.id} (${tx.amount} coins) remains untouched. A new rev_${tx.id} entry will be appended.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Mandatory audit reason") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(enabled = reason.trim().length >= 5, onClick = {
                    onReverseTransaction(tx.id, reason.trim())
                    reverseTarget = null
                }) { Text("Post Reversal", color = VeloraCrimson) }
            },
            dismissButton = { TextButton(onClick = { reverseTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AdminAnalyticsSection(
    users: List<UserProfile>,
    breakdown: EconomyAnalyticsBreakdown
) {
    val countryPoints = remember(users) { AdminLogic.groupUsersByCountry(users) }
    LazyColumn(
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), goldBorder = true) {
                Text(
                    text = "Accounting Clarity: Verified Play Store purchases, promotional coin issuance, and virtual coins spent on gifts are strictly separated. Virtual coins spent are NOT cash revenue.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BusinessMetricTile("Verified Purchases", breakdown.verifiedPurchasesCount.toString(), Icons.Rounded.ReceiptLong, VeloraEmerald, Modifier.weight(1f))
                BusinessMetricTile("VIP Purchases", breakdown.totalVipPurchases.toString(), Icons.Rounded.Info, VeloraGold, Modifier.weight(1f))
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BusinessMetricTile("Purchased Coins", breakdown.totalCoinsCreditedFromPurchases.toString(), Icons.Rounded.ReceiptLong, VeloraAqua, Modifier.weight(1f))
                BusinessMetricTile("Promo Coins Issued", breakdown.totalPromoCoinsCredited.toString(), Icons.Rounded.Campaign, VeloraViolet, Modifier.weight(1f))
            }
        }
        item {
            BusinessMetricTile("Virtual Coins Spent on Gifts (${breakdown.totalGiftTransactions} gifts)", breakdown.totalVirtualCoinsSpentOnGifts.toString(), Icons.Rounded.ReceiptLong, VeloraGold, Modifier.fillMaxWidth())
        }
        item {
            SimpleBarChart(
                title = "User Distribution by Country",
                points = countryPoints,
                emptyMessage = "No registered user country data yet."
            )
        }
    }
}

@Composable
fun AdminNotificationsSection(
    logs: List<AdminNotificationLog>,
    onBroadcast: (title: String, body: String, category: String, audienceType: String, targetRole: String, targetIds: List<String>) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("PLATFORM") }
    var audience by remember { mutableStateOf("ALL_USERS") }
    var targetRole by remember { mutableStateOf("HOST") }
    var targetIdsText by remember { mutableStateOf("") }

    LazyColumn(contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), goldBorder = true) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Broadcast Announcement", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                    OutlinedTextField(value = title, onValueChange = { if (it.length <= 120) title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = body, onValueChange = { if (it.length <= 600) body = it }, label = { Text("Message body") }, maxLines = 4, modifier = Modifier.fillMaxWidth())
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AdminLogic.NOTIFICATION_CATEGORIES.take(3).forEach { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ALL_USERS", "ROLE", "SELECTED_USERS").forEach { aud ->
                            FilterChip(selected = audience == aud, onClick = { audience = aud }, label = { Text(aud.replace("_", " ")) })
                        }
                    }
                    if (audience == "ROLE") {
                        OutlinedTextField(value = targetRole, onValueChange = { targetRole = it.uppercase() }, label = { Text("Target Role (HOST, AGENCY_OWNER, BD, ...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    if (audience == "SELECTED_USERS") {
                        OutlinedTextField(value = targetIdsText, onValueChange = { targetIdsText = it }, label = { Text("Comma-separated UIDs") }, modifier = Modifier.fillMaxWidth())
                    }
                    VeloraGradientButton(
                        text = "Send Broadcast",
                        enabled = title.isNotBlank() && body.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            val ids = targetIdsText.split(",").map { it.trim() }.filter { it.isNotBlank() }
                            onBroadcast(title.trim(), body.trim(), category, audience, targetRole.trim(), ids)
                            title = ""
                            body = ""
                        }
                    )
                }
            }
        }
        item { Text("Recent Broadcast Logs (${logs.size})", fontWeight = FontWeight.SemiBold) }
        items(logs, key = { it.id }) { log ->
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(log.title, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        RolePillBadge(log.category, VeloraAqua)
                    }
                    Text(log.body, style = MaterialTheme.typography.bodySmall)
                    Text("Audience: ${log.audienceType} · Recipients: ${log.recipientCount}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun AdminSettingsSection(
    isSuperAdmin: Boolean,
    settings: PlatformSettings,
    onSave: (PlatformSettings) -> Unit
) {
    var draft by remember(settings) { mutableStateOf(settings) }
    LazyColumn(contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), goldBorder = true) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Platform Configuration (Super Admin Only)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                    OutlinedTextField(value = draft.platformName, onValueChange = { draft = draft.copy(platformName = it) }, label = { Text("Platform Name") }, enabled = isSuperAdmin, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = draft.appDescription, onValueChange = { draft = draft.copy(appDescription = it) }, label = { Text("Tagline / Description") }, enabled = isSuperAdmin, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = draft.appLogoUrl, onValueChange = { draft = draft.copy(appLogoUrl = it) }, label = { Text("Logo URL") }, enabled = isSuperAdmin, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = draft.supportEmail, onValueChange = { draft = draft.copy(supportEmail = it) }, label = { Text("Support Email") }, enabled = isSuperAdmin, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = draft.privacyPolicyUrl, onValueChange = { draft = draft.copy(privacyPolicyUrl = it) }, label = { Text("Privacy Policy URL") }, enabled = isSuperAdmin, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = draft.termsUrl, onValueChange = { draft = draft.copy(termsUrl = it) }, label = { Text("Terms of Service URL") }, enabled = isSuperAdmin, singleLine = true, modifier = Modifier.fillMaxWidth())

                    SettingToggle("Maintenance Mode", draft.maintenanceMode, isSuperAdmin) { draft = draft.copy(maintenanceMode = it) }
                    SettingToggle("Registration Enabled", draft.registrationEnabled, isSuperAdmin) { draft = draft.copy(registrationEnabled = it) }
                    SettingToggle("Room Creation Enabled", draft.roomCreationEnabled, isSuperAdmin) { draft = draft.copy(roomCreationEnabled = it) }
                    SettingToggle("Virtual Gifts Enabled", draft.giftsEnabled, isSuperAdmin) { draft = draft.copy(giftsEnabled = it) }
                    SettingToggle("VIP Club Enabled", draft.vipEnabled, isSuperAdmin) { draft = draft.copy(vipEnabled = it) }
                    SettingToggle("Coin Packages Enabled", draft.coinPackagesEnabled, isSuperAdmin) { draft = draft.copy(coinPackagesEnabled = it) }
                    SettingToggle("Notifications Enabled", draft.notificationsEnabled, isSuperAdmin) { draft = draft.copy(notificationsEnabled = it) }

                    VeloraGradientButton(
                        text = "Save Platform Settings",
                        enabled = isSuperAdmin,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onSave(draft) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingToggle(label: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}

@Composable
fun AdminAuditLogsSection(logs: List<StructuredAuditLog>) {
    LazyColumn(contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (logs.isEmpty()) {
            item { EmptyStatePanel(Icons.Rounded.ReceiptLong, "Audit Log Empty", "All privileged admin actions appear here as immutable append-only records.") }
        } else {
            items(logs, key = { it.id }) { log ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(log.action, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            RolePillBadge(log.result.ifBlank { "SUCCESS" }, if (log.result == "DENIED") VeloraCrimson else VeloraEmerald)
                        }
                        Text("Actor: ${log.adminId} (${log.adminRole.ifBlank { "ADMIN" }}) → ${log.targetType}: ${log.targetId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (log.previousState.isNotBlank() || log.newState.isNotBlank()) {
                            Text("${log.previousState} → ${log.newState}", style = MaterialTheme.typography.labelSmall, color = VeloraGold)
                        }
                        if (log.reason.isNotBlank()) Text("Reason: ${log.reason}", style = MaterialTheme.typography.bodySmall)
                        if (log.summary.isNotBlank()) Text(log.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminExportsSection(
    isSuperAdmin: Boolean,
    users: List<UserProfile>,
    agencies: List<Agency>,
    hosts: List<HostProfile>,
    transactions: List<WalletTransaction>,
    reports: List<ExtendedReport>,
    exportHistory: List<DataExportRecord>,
    onLogExport: (exportType: String, recordCount: Int) -> Unit
) {
    val context = LocalContext.current
    fun shareCsv(type: String, count: Int, csv: String) {
        onLogExport(type, count)
        shareTextCsv(context, "Velora ${type.lowercase()} export (PII-redacted)", csv)
    }

    LazyColumn(contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), goldBorder = true) {
                Text(stringResource(R.string.admin_backup_notice), style = MaterialTheme.typography.bodySmall)
            }
        }
        item {
            val exports = listOf(
                Triple("USERS", users.size) { AdminLogic.exportUsersCsv(users) },
                Triple("AGENCIES", agencies.size) { AdminLogic.exportAgenciesCsv(agencies) },
                Triple("HOSTS", hosts.size) { AdminLogic.exportHostsCsv(hosts) },
                Triple("TRANSACTIONS", transactions.size) { AdminLogic.exportTransactionsCsv(transactions) },
                Triple("REPORTS", reports.size) { AdminLogic.exportReportsCsv(reports) }
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                exports.forEach { (type, count, builder) ->
                    OutlinedButton(
                        enabled = isSuperAdmin,
                        onClick = { shareCsv(type, count, builder()) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null)
                        Text("  Export $type CSV ($count rows, redacted)")
                    }
                }
            }
        }
        item { Text("Audit Export History (${exportHistory.size})", fontWeight = FontWeight.SemiBold) }
        items(exportHistory, key = { it.id }) { rec ->
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("${rec.exportType} · ${rec.recordCount} rows · ${rec.privacyLevel} · by ${rec.requestedBy}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

private fun shareTextCsv(context: Context, subject: String, csv: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, csv)
    }
    context.startActivity(Intent.createChooser(send, subject))
}

@Composable
fun AdminPermissionsMatrixSection() {
    val rows = listOf(
        "SUPER_ADMIN" to "All 17 modules, role grant/revoke, compensating reversals, ownership transfer, platform settings, exports",
        "ADMIN" to "Dashboard, Users, Rooms, Hosts, Agencies, BDs, Gifts, VIP, Moderation, Notify, Analytics, Audit",
        "MODERATOR" to "Dashboard, Rooms monitoring, Moderation reports, Permissions Matrix only",
        "BD" to "BD Workspace: assigned agencies, agency leads, announcements (no admin access)",
        "AGENCY_OWNER" to "Agency Portal: own agency hosts, managers, recruitment (no admin access)",
        "HOST" to "Host Portal: live hours, gift stats, studio rooms (no admin access)",
        "USER" to "Standard social live voice rooms, wallet, gifts, VIP, messaging"
    )
    LazyColumn(contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(rows, key = { it.first }) { (role, scope) ->
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    RolePillBadge(role.replace("_", " "), if (role == "SUPER_ADMIN") VeloraGold else VeloraViolet)
                    Text(scope, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}
