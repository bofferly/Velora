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
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.common.BusinessMath
import com.example.core.designsystem.EmptyStatePanel
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.VeloraBackdrop
import com.example.core.designsystem.VeloraGradientButton
import com.example.data.models.Agency
import com.example.data.models.AgencyApplication
import com.example.data.models.BDAgencyAssignment
import com.example.data.models.BusinessAnnouncement
import com.example.data.models.BusinessDeveloper
import com.example.data.models.UserProfile
import com.example.ui.theme.VeloraAqua
import com.example.ui.theme.VeloraEmerald
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraViolet

@Composable
fun BdPortalScreen(
    profile: UserProfile?,
    bdProfile: BusinessDeveloper?,
    assignedAgencies: List<Agency>,
    assignments: List<BDAgencyAssignment>,
    recommendedApps: List<AgencyApplication>,
    announcements: List<BusinessAnnouncement>,
    onBack: () -> Unit,
    onRecommendAgency: (
        name: String,
        ownerName: String,
        desc: String,
        country: String,
        region: String,
        contact: String,
        bizInfo: String
    ) -> Unit,
    onSendAnnouncement: (targetAgencyId: String, title: String, body: String) -> Unit
) {
    val bdId = profile?.userId.orEmpty()
    val isBd = bdProfile?.status == "ACTIVE" || profile?.role == "BD" || profile?.role == "ADMIN" || profile?.role == "SUPER_ADMIN"
    val summary = remember(assignedAgencies, recommendedApps, bdId) {
        BusinessMath.computeBdSummary(
            assignedAgencies = assignedAgencies,
            agencyApps = recommendedApps,
            bdId = bdId,
            monthlyRecruits = recommendedApps.count { it.status == "APPROVED" }.toLong()
        )
    }
    var tab by remember { mutableIntStateOf(0) }

    // Recommend Agency Lead Form
    var leadName by remember { mutableStateOf("") }
    var leadOwnerName by remember { mutableStateOf("") }
    var leadDesc by remember { mutableStateOf("") }
    var leadCountry by remember { mutableStateOf(bdProfile?.country?.ifBlank { "Global" } ?: "Global") }
    var leadRegion by remember { mutableStateOf("Global") }
    var leadContact by remember { mutableStateOf("") }
    var leadBizInfo by remember { mutableStateOf("") }
    var leadConfirm by remember { mutableStateOf(false) }

    // Announcement
    var annTitle by remember { mutableStateOf("") }
    var annBody by remember { mutableStateOf("") }
    var targetAgencyId by remember(assignedAgencies) { mutableStateOf(assignedAgencies.firstOrNull()?.id.orEmpty()) }

    VeloraBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp)
        ) {
            PortalTopBar(stringResource(R.string.bd_portal_title), onBack)

            ScrollableTabRow(
                selectedTabIndex = tab,
                containerColor = Color.Transparent,
                contentColor = VeloraGold,
                edgePadding = 0.dp
            ) {
                listOf("Overview", "Agencies", "Leads (${recommendedApps.size})", "Announce").forEachIndexed { idx, label ->
                    Tab(selected = tab == idx, onClick = { tab = idx }, text = { Text(label) })
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!isBd) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Rounded.BusinessCenter,
                            title = "BD Access Required",
                            subtitle = "Business Developer accounts are appointed strictly by Velora Administrators. Your assigned agencies and lead tracker appear here once approved."
                        )
                    }
                    item { BackendSecurityNotice() }
                } else {
                    when (tab) {
                        0 -> {
                            item {
                                BusinessHeroBanner(
                                    eyebrow = "BUSINESS DEVELOPER",
                                    title = bdProfile?.displayName?.ifBlank { profile?.displayName ?: "BD Partner" } ?: "BD Partner",
                                    subtitle = "BD ID ${bdProfile?.bdCode?.ifBlank { "Assigned by Admin" } ?: "Assigned by Admin"} · ${bdProfile?.country ?: "Global"}",
                                    badgeLabel = bdProfile?.status ?: "ACTIVE",
                                    badgeColor = VeloraEmerald
                                )
                            }
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    BusinessMetricTile("Assigned", summary.assignedAgencies.toString(), Icons.Rounded.Apartment, VeloraGold, Modifier.weight(1f))
                                    BusinessMetricTile("Active Agencies", summary.activeAgencies.toString(), Icons.Rounded.TrendingUp, VeloraEmerald, Modifier.weight(1f))
                                }
                            }
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    BusinessMetricTile("Total Hosts", summary.totalAssignedHosts.toString(), Icons.Rounded.Groups, VeloraAqua, Modifier.weight(1f))
                                    BusinessMetricTile("Leads Sent", summary.recommendedApplications.toString(), Icons.Rounded.PersonAdd, VeloraViolet, Modifier.weight(1f))
                                }
                            }
                            item {
                                SimpleBarChart(
                                    title = "Hosts per Assigned Agency",
                                    points = assignedAgencies.take(6).map { it.name.take(8) to it.memberCount.toFloat() },
                                    emptyMessage = "No agencies assigned yet. Administrators assign agencies to your BD profile."
                                )
                            }
                        }

                        1 -> {
                            if (assignedAgencies.isEmpty()) {
                                item {
                                    EmptyStatePanel(
                                        icon = Icons.Rounded.Apartment,
                                        title = "No Assigned Agencies",
                                        subtitle = "BDs are strictly scoped to agencies explicitly assigned by Administrators."
                                    )
                                }
                            } else items(assignedAgencies, key = { it.id }) { ag ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(ag.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                                            AppStatusBadge(ag.status)
                                        }
                                        Text("${ag.agencyCode.ifBlank { ag.id.take(8) }} · ${ag.country} · ${ag.memberCount} hosts", style = MaterialTheme.typography.labelSmall, color = VeloraGold)
                                        if (ag.contactDetails.isNotBlank()) {
                                            Text("Contact: ${ag.contactDetails}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                            if (assignments.isNotEmpty()) {
                                item { Text("Active Assignments (${assignments.size})", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground) }
                                items(assignments, key = { it.id }) { a ->
                                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                                        Text("${a.agencyName} · ${a.status}", style = MaterialTheme.typography.bodySmall, color = VeloraAqua)
                                    }
                                }
                            }
                        }

                        2 -> {
                            item {
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("Recommend Agency Lead", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                                        OutlinedTextField(value = leadName, onValueChange = { if (it.length <= 60) leadName = it }, label = { Text("Agency Name") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("bd_lead_name_input"))
                                        OutlinedTextField(value = leadOwnerName, onValueChange = { if (it.length <= 60) leadOwnerName = it }, label = { Text("Owner Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                        OutlinedTextField(value = leadDesc, onValueChange = { if (it.length <= 400) leadDesc = it }, label = { Text("Onboarding Summary") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(value = leadCountry, onValueChange = { leadCountry = it }, label = { Text("Country") }, singleLine = true, modifier = Modifier.weight(1f))
                                            OutlinedTextField(value = leadRegion, onValueChange = { leadRegion = it }, label = { Text("Region") }, singleLine = true, modifier = Modifier.weight(1f))
                                        }
                                        OutlinedTextField(value = leadContact, onValueChange = { leadContact = it }, label = { Text("Contact Info") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                        OutlinedTextField(value = leadBizInfo, onValueChange = { leadBizInfo = it }, label = { Text("Business Notes") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Checkbox(checked = leadConfirm, onCheckedChange = { leadConfirm = it })
                                            Text("Confirm lead details were verified for admin review.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                        }
                                        VeloraGradientButton(
                                            text = "Submit Agency Lead",
                                            enabled = leadConfirm && leadName.trim().length >= 2 && leadDesc.trim().length >= 5,
                                            testTag = "bd_submit_lead_button",
                                            modifier = Modifier.fillMaxWidth(),
                                            onClick = {
                                                onRecommendAgency(leadName, leadOwnerName, leadDesc, leadCountry, leadRegion, leadContact, leadBizInfo)
                                                leadName = ""; leadOwnerName = ""; leadDesc = ""; leadContact = ""; leadBizInfo = ""; leadConfirm = false
                                            }
                                        )
                                    }
                                }
                            }
                            items(recommendedApps, key = { it.id }) { app ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(app.agencyName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                            Text("${app.country} · ${app.agencyCode.ifBlank { "Lead" }}", style = MaterialTheme.typography.labelSmall, color = VeloraGold)
                                        }
                                        AppStatusBadge(app.status)
                                    }
                                }
                            }
                        }

                        3 -> {
                            item {
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("BD Communication", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                        OutlinedTextField(value = targetAgencyId, onValueChange = { targetAgencyId = it }, label = { Text("Target Agency ID (optional for admins)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                        OutlinedTextField(value = annTitle, onValueChange = { if (it.length <= 100) annTitle = it }, label = { Text("Announcement Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                        OutlinedTextField(value = annBody, onValueChange = { if (it.length <= 500) annBody = it }, label = { Text("Message Body") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                                        VeloraGradientButton(
                                            text = "Send BD Message",
                                            enabled = annTitle.isNotBlank() && annBody.isNotBlank(),
                                            modifier = Modifier.fillMaxWidth(),
                                            onClick = {
                                                onSendAnnouncement(targetAgencyId, annTitle, annBody)
                                                annTitle = ""; annBody = ""
                                            }
                                        )
                                    }
                                }
                            }
                            items(announcements.take(10), key = { it.id }) { ann ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(ann.title, style = MaterialTheme.typography.titleSmall, color = VeloraGold)
                                        Text(ann.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("${ann.senderName} · ${ann.audienceType}", style = MaterialTheme.typography.labelSmall, color = VeloraAqua)
                                    }
                                }
                            }
                        }
                    }
                    item { BackendSecurityNotice() }
                }
            }
        }
    }
}
