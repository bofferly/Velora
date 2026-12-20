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
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import com.example.core.common.BusinessMath
import com.example.core.common.VeloraConstants
import com.example.core.designsystem.EmptyStatePanel
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.VeloraAvatar
import com.example.core.designsystem.VeloraBackdrop
import com.example.core.designsystem.VeloraGradientButton
import com.example.data.models.AchievementRecord
import com.example.data.models.Agency
import com.example.data.models.BusinessAnnouncement
import com.example.data.models.HostApplication
import com.example.data.models.HostPerformance
import com.example.data.models.HostProfile
import com.example.data.models.UserProfile
import com.example.ui.theme.VeloraAqua
import com.example.ui.theme.VeloraCrimson
import com.example.ui.theme.VeloraEmerald
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraRose
import com.example.ui.theme.VeloraViolet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HostPortalScreen(
    profile: UserProfile?,
    hostProfile: HostProfile?,
    hostPerformance: List<HostPerformance>,
    applications: List<HostApplication>,
    activeAgencies: List<Agency>,
    achievements: List<AchievementRecord>,
    announcements: List<BusinessAnnouncement>,
    onBack: () -> Unit,
    onCreateRoom: () -> Unit,
    onContactAgency: (ownerId: String, agencyName: String) -> Unit,
    onSubmitApplication: (
        fullName: String,
        username: String,
        country: String,
        language: String,
        ageEligible: Boolean,
        experience: String,
        introduction: String,
        avatarUrl: String,
        category: String,
        schedule: String,
        agencyId: String,
        agencyName: String
    ) -> Unit
) {
    val isApprovedHost = profile?.hostApproved == true || hostProfile?.status == "ACTIVE"
    val hasPending = remember(applications, profile?.userId) {
        val uid = profile?.userId.orEmpty()
        uid.isNotBlank() && BusinessMath.hasDuplicatePendingHostApplication(applications, uid)
    }
    val currentMonthKey = remember { SimpleDateFormat("yyyy-MM", Locale.US).format(Date()) }
    val summary = remember(hostPerformance, currentMonthKey) {
        BusinessMath.computeHostSummary(hostPerformance, currentMonthKey)
    }
    val myAgency = remember(activeAgencies, hostProfile, profile) {
        val targetId = hostProfile?.agencyId?.ifBlank { profile?.agencyId.orEmpty() }.orEmpty()
        activeAgencies.firstOrNull { it.id == targetId }
    }
    val agencyAnnouncements = remember(announcements, myAgency) {
        announcements.filter {
            it.audienceType == "ALL_AGENCIES" || (myAgency != null && it.targetAgencyId == myAgency.id)
        }.take(5)
    }

    var fullName by remember(profile?.displayName) { mutableStateOf(profile?.displayName.orEmpty()) }
    var username by remember(profile?.username) { mutableStateOf(profile?.username.orEmpty()) }
    var country by remember(profile?.country) { mutableStateOf(profile?.country?.ifBlank { "Global" } ?: "Global") }
    var language by remember(profile?.language) { mutableStateOf(profile?.language?.ifBlank { "English" } ?: "English") }
    var category by remember { mutableStateOf(VeloraConstants.ROOM_CATEGORIES.first()) }
    var schedule by remember { mutableStateOf("") }
    var experience by remember { mutableStateOf("") }
    var introduction by remember { mutableStateOf("") }
    var avatarUrl by remember(profile?.avatarUrl) { mutableStateOf(profile?.avatarUrl.orEmpty()) }
    var selectedAgencyId by remember { mutableStateOf("") }
    var ageConfirmed by remember { mutableStateOf(false) }

    VeloraBackdrop {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { PortalTopBar(stringResource(R.string.host_portal_title), onBack) }

            item {
                BusinessHeroBanner(
                    eyebrow = if (isApprovedHost) "VERIFIED STAGE HOST" else "HOST APPLICATION",
                    title = if (isApprovedHost) hostProfile?.displayName?.ifBlank { profile?.displayName ?: "Velora Host" } ?: "Velora Host"
                    else "Become a Velora Host",
                    subtitle = if (isApprovedHost) {
                        "Host ID ${hostProfile?.hostCode?.ifBlank { "PENDING" } ?: "PENDING"} · Level ${hostProfile?.hostLevel ?: profile?.level ?: 1L}"
                    } else {
                        "Lead official live voice stages, earn virtual gifts, and grow with partner agencies."
                    },
                    badgeLabel = if (isApprovedHost) hostProfile?.status ?: "ACTIVE" else if (hasPending) "PENDING" else "OPEN",
                    badgeColor = if (isApprovedHost) VeloraEmerald else VeloraGold
                )
            }

            if (isApprovedHost) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), goldBorder = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            VeloraAvatar(
                                imageUrl = hostProfile?.avatarUrl?.ifBlank { profile?.avatarUrl },
                                displayName = hostProfile?.displayName?.ifBlank { profile?.displayName ?: "H" } ?: "H",
                                size = 56.dp,
                                showOnlineDot = true
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    hostProfile?.displayName?.ifBlank { profile?.displayName ?: "Host" } ?: "Host",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "ID ${hostProfile?.hostCode?.ifBlank { "Assigned on sync" } ?: "Assigned on sync"} · ${hostProfile?.country ?: profile?.country ?: "Global"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VeloraGold
                                )
                                Text(
                                    if (myAgency != null) "Agency: ${myAgency.name} (${myAgency.agencyCode.ifBlank { "Partner" }})"
                                    else "Independent Host",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        VeloraGradientButton(
                            text = "Go Live",
                            icon = Icons.Rounded.Mic,
                            onClick = onCreateRoom,
                            testTag = "host_create_room_button",
                            modifier = Modifier.weight(1f)
                        )
                        if (myAgency != null) {
                            OutlinedButton(
                                onClick = { onContactAgency(myAgency.ownerId, myAgency.name) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("host_contact_agency_button")
                            ) {
                                Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                                Text("Agency")
                            }
                        }
                    }
                }

                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BusinessMetricTile(
                            label = "Live Hours",
                            value = String.format(Locale.US, "%.1fh", summary.totalLiveHours),
                            icon = Icons.Rounded.Timer,
                            accent = VeloraAqua,
                            modifier = Modifier.weight(1f)
                        )
                        BusinessMetricTile(
                            label = "Sessions",
                            value = summary.totalSessions.toString(),
                            icon = Icons.Rounded.Schedule,
                            accent = VeloraViolet,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BusinessMetricTile(
                            label = "Gifts Received",
                            value = summary.totalGiftsReceived.toString(),
                            icon = Icons.Rounded.CardGiftcard,
                            accent = VeloraRose,
                            modifier = Modifier.weight(1f)
                        )
                        BusinessMetricTile(
                            label = "Gift Coins",
                            value = "%,d".format(summary.totalGiftCoins),
                            icon = Icons.Rounded.TrendingUp,
                            accent = VeloraGold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    SimpleBarChart(
                        title = "Monthly & Daily Activity (Minutes)",
                        points = hostPerformance.takeLast(6).map { rec ->
                            rec.periodKey.takeLast(5) to rec.liveMinutes.toFloat()
                        },
                        emptyMessage = "No host performance logs recorded yet. Real live session durations populate here from the backend."
                    )
                }

                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Host Achievements", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            if (achievements.isEmpty()) {
                                Text(
                                    "No unlocked achievements yet. Complete live sessions and community goals to earn badges.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                achievements.take(5).forEach { ach ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.MilitaryTech, contentDescription = null, tint = VeloraGold)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(ach.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                            Text(ach.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (agencyAnnouncements.isNotEmpty()) {
                    item { Text("Agency & Platform Announcements", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground) }
                    items(agencyAnnouncements, key = { it.id }) { ann ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(ann.title, style = MaterialTheme.typography.titleSmall, color = VeloraGold)
                                Text(ann.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("From ${ann.senderName} (${ann.senderRole})", style = MaterialTheme.typography.labelSmall, color = VeloraAqua)
                            }
                        }
                    }
                }
            } else {
                // Application Form (disabled when duplicate pending/under_review exists)
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Host Application Form", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                            if (hasPending) {
                                Text(
                                    "You already have a pending or under-review application. Duplicate submissions are disabled until your current review finishes.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VeloraGold
                                )
                            }
                            Text(
                                "User ID: ${profile?.userId?.take(12)?.ifBlank { "Signed in" } ?: "—"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(value = fullName, onValueChange = { if (it.length <= 60) fullName = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("host_fullname_input"))
                            OutlinedTextField(value = username, onValueChange = { if (it.length <= 40) username = it }, label = { Text("Username") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(value = country, onValueChange = { if (it.length <= 60) country = it }, label = { Text("Country") }, singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = language, onValueChange = { if (it.length <= 40) language = it }, label = { Text("Language") }, singleLine = true, modifier = Modifier.weight(1f))
                            }
                            Text("Preferred Category", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                VeloraConstants.ROOM_CATEGORIES.forEach { cat ->
                                    FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                                }
                            }
                            OutlinedTextField(value = experience, onValueChange = { if (it.length <= 500) experience = it }, label = { Text("Hosting Experience (min 5 chars)") }, maxLines = 3, modifier = Modifier.fillMaxWidth().testTag("host_experience_input"))
                            OutlinedTextField(value = introduction, onValueChange = { if (it.length <= 400) introduction = it }, label = { Text("Short Introduction") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = schedule, onValueChange = { if (it.length <= 160) schedule = it }, label = { Text("Weekly Schedule (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = avatarUrl, onValueChange = { if (it.length <= 500) avatarUrl = it }, label = { Text("Profile Picture URL (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                            if (activeAgencies.isNotEmpty()) {
                                Text("Select Partner Agency (optional)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilterChip(
                                        selected = selectedAgencyId.isBlank(),
                                        onClick = { selectedAgencyId = "" },
                                        label = { Text("Independent") }
                                    )
                                    activeAgencies.forEach { ag ->
                                        FilterChip(
                                            selected = selectedAgencyId == ag.id,
                                            onClick = { selectedAgencyId = ag.id },
                                            label = { Text(ag.name) }
                                        )
                                    }
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Checkbox(checked = ageConfirmed, onCheckedChange = { ageConfirmed = it }, modifier = Modifier.testTag("host_age_checkbox"))
                                Text("I confirm I am 18+ and eligible to host on Velora.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            }

                            VeloraGradientButton(
                                text = "Submit Host Application",
                                enabled = !hasPending && ageConfirmed && fullName.trim().length >= 2 && experience.trim().length >= 5,
                                testTag = "host_submit_application_button",
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    val chosen = activeAgencies.firstOrNull { it.id == selectedAgencyId }
                                    onSubmitApplication(
                                        fullName,
                                        username,
                                        country,
                                        language,
                                        ageConfirmed,
                                        experience,
                                        introduction,
                                        avatarUrl,
                                        category,
                                        schedule,
                                        chosen?.id.orEmpty(),
                                        chosen?.name.orEmpty()
                                    )
                                    experience = ""; introduction = ""
                                }
                            )
                        }
                    }
                }
            }

            if (applications.isNotEmpty()) {
                item { Text("Application Status History", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground) }
                items(applications, key = { it.id }) { app ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${app.preferredCategory} · ${app.agencyName.ifBlank { "Independent" }}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                AppStatusBadge(app.status)
                            }
                            Text(app.experience, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                            if (app.status.equals("REJECTED", ignoreCase = true) && app.rejectionReason.isNotBlank()) {
                                Text(
                                    "Rejection reason: ${app.rejectionReason}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VeloraCrimson
                                )
                            }
                        }
                    }
                }
            } else if (!isApprovedHost) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Rounded.Apartment,
                        title = "No Host Applications Yet",
                        subtitle = "Submit the form above to apply for verified host status and analytics."
                    )
                }
            }

            item { BackendSecurityNotice() }
        }
    }
}
