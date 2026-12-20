package com.example.feature.admin

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Verified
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.common.AdminLogic
import com.example.core.common.UserRole
import com.example.core.designsystem.EmptyStatePanel
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.RolePillBadge
import com.example.core.designsystem.VeloraAvatar
import com.example.core.designsystem.VeloraGradientButton
import com.example.data.models.AdminRegistryEntry
import com.example.data.models.UserProfile
import com.example.ui.theme.VeloraAqua
import com.example.ui.theme.VeloraCrimson
import com.example.ui.theme.VeloraEmerald
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraViolet

@Composable
fun AdminUsersSection(
    users: List<UserProfile>,
    actorRole: UserRole,
    onUserAction: (targetUserId: String, action: String, reason: String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var roleFilter by remember { mutableStateOf("ALL") }
    var statusFilter by remember { mutableStateOf("ALL") }
    var selectedUser by remember { mutableStateOf<UserProfile?>(null) }
    var actionTarget by remember { mutableStateOf<Pair<UserProfile, String>?>(null) }

    val filtered = remember(users, query, roleFilter, statusFilter) {
        val q = query.trim().lowercase()
        users.filter { u ->
            val matchesQ = q.isEmpty() ||
                u.displayName.lowercase().contains(q) ||
                u.username.lowercase().contains(q) ||
                u.userId.lowercase().contains(q) ||
                u.numericId.lowercase().contains(q) ||
                u.country.lowercase().contains(q)
            val matchesRole = roleFilter == "ALL" || u.role.uppercase() == roleFilter
            val matchesStatus = when (statusFilter) {
                "ACTIVE" -> u.profileVisible
                "RESTRICTED" -> !u.profileVisible
                "ONLINE" -> u.onlineStatus == "online" || u.onlineStatus == "live"
                else -> true
            }
            matchesQ && matchesRole && matchesStatus
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            label = { Text("Search username, UID, numeric ID, or country") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("admin_users_search_input")
        )

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("ALL", "ACTIVE", "ONLINE", "RESTRICTED").forEach { st ->
                FilterChip(
                    selected = statusFilter == st,
                    onClick = { statusFilter = st },
                    label = { Text(st) }
                )
            }
            listOf("ALL", "USER", "HOST", "AGENCY_OWNER", "BD", "MODERATOR", "ADMIN", "SUPER_ADMIN").forEach { r ->
                FilterChip(
                    selected = roleFilter == r,
                    onClick = { roleFilter = r },
                    label = { Text(r.replace("_", " ")) }
                )
            }
        }

        if (filtered.isEmpty()) {
            EmptyStatePanel(
                icon = Icons.Rounded.ManageAccounts,
                title = "No Matching Accounts",
                subtitle = "Adjust filters or wait for registered users to sync from Firestore."
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(
                        text = "${filtered.size} of ${users.size} users",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(filtered, key = { it.userId.ifBlank { it.id } }) { u ->
                    val role = UserRole.safeParse(u.role)
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { selectedUser = u }
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                VeloraAvatar(
                                    imageUrl = u.avatarUrl,
                                    displayName = u.displayName,
                                    size = 44.dp,
                                    showOnlineDot = u.onlineStatus == "online" || u.onlineStatus == "live"
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = u.displayName.ifBlank { "Member" },
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "@${u.username} · ID ${u.numericId} · ${u.country}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                RolePillBadge(
                                    label = role.label,
                                    accent = if (role.isAdminRole) VeloraGold else VeloraViolet
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RolePillBadge(
                                    label = if (u.profileVisible) "Active" else "Restricted",
                                    accent = if (u.profileVisible) VeloraEmerald else VeloraCrimson
                                )
                                if (u.hostApproved) {
                                    RolePillBadge("Host Verified", VeloraAqua)
                                }
                                if (u.vipTier != "NONE") {
                                    RolePillBadge(u.vipTier, VeloraGold)
                                }
                            }
                            if (actorRole.isAdminRole) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TextButton(onClick = { actionTarget = u to "SUSPEND" }) {
                                        Icon(Icons.Rounded.Block, contentDescription = null, tint = VeloraCrimson)
                                        Text(" Suspend", color = VeloraCrimson)
                                    }
                                    TextButton(onClick = { actionTarget = u to "RESTORE" }) {
                                        Icon(Icons.Rounded.Restore, contentDescription = null, tint = VeloraEmerald)
                                        Text(" Restore", color = VeloraEmerald)
                                    }
                                    TextButton(onClick = { actionTarget = u to "VERIFY" }) {
                                        Icon(Icons.Rounded.Verified, contentDescription = null, tint = VeloraGold)
                                        Text(" Verify", color = VeloraGold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedUser?.let { u ->
        AlertDialog(
            onDismissRequest = { selectedUser = null },
            title = { Text(u.displayName.ifBlank { "Account Details" }) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("UID: ${u.userId}", style = MaterialTheme.typography.bodySmall)
                    Text("Numeric ID: ${u.numericId}", style = MaterialTheme.typography.bodySmall)
                    Text("Username: @${u.username}", style = MaterialTheme.typography.bodySmall)
                    Text("Role: ${u.role}", style = MaterialTheme.typography.bodySmall)
                    Text("Country / Language: ${u.country} / ${u.language}", style = MaterialTheme.typography.bodySmall)
                    Text("VIP / Level: ${u.vipTier} / Lv.${u.level}", style = MaterialTheme.typography.bodySmall)
                    Text("Visible: ${u.profileVisible} · Status: ${u.onlineStatus}", style = MaterialTheme.typography.bodySmall)
                    Text("Host Approved: ${u.hostApproved} · Agency: ${u.agencyId.ifBlank { "Independent" }}", style = MaterialTheme.typography.bodySmall)
                    Text("Followers: ${u.followersCount} · Gifts Received: ${u.giftsReceivedCount}", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedUser = null }) { Text("Close") }
            }
        )
    }

    actionTarget?.let { (user, action) ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { actionTarget = null },
            title = { Text("$action ${user.displayName}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("All user actions are executed server-side and recorded in the immutable audit log.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { if (it.length <= 240) reason = it },
                        label = { Text("Required audit reason") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = reason.trim().length >= 3,
                    onClick = {
                        onUserAction(user.userId, action, reason.trim())
                        actionTarget = null
                    }
                ) { Text("Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { actionTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun AdminRolesSection(
    users: List<UserProfile>,
    adminRegistry: List<AdminRegistryEntry>,
    actorUid: String,
    actorRole: UserRole,
    onAssignRole: (targetUserId: String, newRole: String, reason: String) -> Unit
) {
    var targetUid by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf(UserRole.MODERATOR) }
    var reason by remember { mutableStateOf("") }
    var confirmVisible by remember { mutableStateOf(false) }

    val matchedUser = users.firstOrNull { it.userId == targetUid.trim() || it.numericId == targetUid.trim() }
    val currentTargetRole = UserRole.safeParse(matchedUser?.role)
    val (allowed, guardMsg) = AdminLogic.canAssignRole(
        actorRole = actorRole,
        actorUid = actorUid,
        targetUid = matchedUser?.userId ?: targetUid.trim(),
        currentTargetRole = currentTargetRole,
        newTargetRole = selectedRole
    )

    LazyColumn(
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), goldBorder = true) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = VeloraGold)
                        Text(
                            text = "Assign Platform Role (Super Admin Verified)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "Self-escalation and direct client role writes are blocked. Every change writes actor, previous role, new role, reason, and timestamp to adminAuditLogs.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = targetUid,
                        onValueChange = { targetUid = it },
                        label = { Text("Target User UID or Numeric ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("role_target_uid_input")
                    )
                    matchedUser?.let {
                        Text(
                            text = "Matched: ${it.displayName} (@${it.username}) — current: ${it.role}",
                            style = MaterialTheme.typography.labelSmall,
                            color = VeloraEmerald
                        )
                    }
                    Column {
                        AdminLogic.ALL_ROLES.forEach { role ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                RadioButton(
                                    selected = selectedRole == role,
                                    onClick = { selectedRole = role }
                                )
                                Text("${role.label} (${role.name})", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { if (it.length <= 240) reason = it },
                        label = { Text("Reason for role assignment") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!allowed && targetUid.isNotBlank()) {
                        Text(guardMsg, style = MaterialTheme.typography.bodySmall, color = VeloraCrimson)
                    }
                    VeloraGradientButton(
                        text = "Review & Assign Role",
                        enabled = allowed && targetUid.isNotBlank() && reason.trim().length >= 3,
                        testTag = "role_assign_button",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { confirmVisible = true }
                    )
                }
            }
        }

        item {
            Text(
                text = "Registered Staff & Admin Registry (${adminRegistry.size})",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (adminRegistry.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No secondary staff entries in /admins yet. Bootstrap Super Admin remains active.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(adminRegistry, key = { it.id.ifBlank { it.userId } }) { entry ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.displayName.ifBlank { entry.email.ifBlank { entry.userId } }, fontWeight = FontWeight.SemiBold)
                            Text("UID: ${entry.userId} · Status: ${entry.status}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        RolePillBadge(entry.role, if (entry.role == "SUPER_ADMIN") VeloraGold else VeloraViolet)
                    }
                }
            }
        }
    }

    if (confirmVisible) {
        val resolvedUid = matchedUser?.userId ?: targetUid.trim()
        AlertDialog(
            onDismissRequest = { confirmVisible = false },
            title = { Text("Confirm Role Change") },
            text = {
                Text("Change $resolvedUid from ${currentTargetRole.name} to ${selectedRole.name}?\nReason: ${reason.trim()}")
            },
            confirmButton = {
                TextButton(onClick = {
                    onAssignRole(resolvedUid, selectedRole.name, reason.trim())
                    confirmVisible = false
                    reason = ""
                }) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = VeloraEmerald)
                    Text(" Confirm")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { confirmVisible = false }) { Text("Cancel") }
            }
        )
    }
}
