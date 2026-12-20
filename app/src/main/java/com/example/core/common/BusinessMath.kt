package com.example.core.common

import com.example.data.models.Agency
import com.example.data.models.AgencyApplication
import com.example.data.models.AgencyManager
import com.example.data.models.AgencyMember
import com.example.data.models.AgencyPerformance
import com.example.data.models.BDAgencyAssignment
import com.example.data.models.HostApplication
import com.example.data.models.HostPerformance
import kotlin.math.abs

enum class BusinessPermission {
    APPLY_HOST,
    APPLY_AGENCY,
    ACCESS_HOST_DASHBOARD,
    ACCESS_AGENCY_MEMBER,
    MANAGE_OWN_AGENCY,
    MANAGE_ASSIGNED_AGENCY_TASKS,
    TRANSFER_AGENCY_OWNERSHIP,
    ACCESS_ASSIGNED_BD_AGENCY,
    REVIEW_APPLICATIONS,
    ASSIGN_BD,
    MODIFY_PLATFORM_FINANCE,
    SUPER_ADMIN_SETTINGS
}

data class HostAnalyticsSummary(
    val totalLiveHours: Double,
    val totalSessions: Long,
    val totalGiftsReceived: Long,
    val totalGiftCoins: Long,
    val monthlyLiveHours: Double,
    val monthlySessions: Long,
    val dailyActiveDays: Int
)

data class AgencyAnalyticsSummary(
    val totalHosts: Long,
    val activeHosts: Long,
    val pendingApplications: Long,
    val totalRecruits: Long,
    val monthlyLiveHours: Double,
    val monthlyGiftCoins: Long
)

data class BdAnalyticsSummary(
    val assignedAgencies: Int,
    val totalAssignedHosts: Long,
    val activeAgencies: Int,
    val recommendedApplications: Int,
    val monthlyRecruits: Long
)

/**
 * Pure domain helpers for Phase 4 RBAC validation, duplicate-application prevention,
 * deterministic business ID formatting, and real-data analytics aggregation.
 */
object BusinessMath {
    val HOST_APP_STATUSES = listOf("PENDING", "UNDER_REVIEW", "APPROVED", "REJECTED", "SUSPENDED")
    val AGENCY_APP_STATUSES = listOf("PENDING", "UNDER_REVIEW", "APPROVED", "REJECTED", "SUSPENDED")
    val ACTIVE_APP_STATUSES = setOf("PENDING", "UNDER_REVIEW")
    val MANAGER_DEFAULT_PERMISSIONS = listOf("VIEW_HOSTS", "REVIEW_APPS", "RECRUIT", "VIEW_REPORTS", "MANAGE_TASKS")
    val MANAGER_FORBIDDEN_PERMISSIONS = setOf(
        "TRANSFER_OWNERSHIP",
        "SUPER_ADMIN_SETTINGS",
        "ACCESS_OTHER_AGENCIES",
        "MODIFY_PLATFORM_FINANCE"
    )

    fun generateBusinessCode(prefix: String, seed: String): String {
        val clean = seed.filter { it.isLetterOrDigit() }.uppercase()
        val suffix = if (clean.length >= 6) clean.take(6) else abs(seed.hashCode()).toString().padStart(6, '0').take(6)
        return "${prefix.uppercase()}$suffix"
    }

    fun hasDuplicatePendingHostApplication(existingApps: List<HostApplication>, userId: String): Boolean =
        existingApps.any { it.userId == userId && it.status.uppercase() in ACTIVE_APP_STATUSES }

    fun hasDuplicatePendingAgencyApplication(existingApps: List<AgencyApplication>, ownerId: String): Boolean =
        existingApps.any { it.ownerId == ownerId && it.status.uppercase() in ACTIVE_APP_STATUSES }

    fun hasDuplicateAgencyMember(existingMembers: List<AgencyMember>, agencyId: String, userId: String): Boolean =
        existingMembers.any { it.agencyId == agencyId && it.userId == userId && it.status == "ACTIVE" }

    fun hasDuplicateManager(existingManagers: List<AgencyManager>, agencyId: String, userId: String): Boolean =
        existingManagers.any { it.agencyId == agencyId && it.userId == userId && it.status == "ACTIVE" }

    fun hasDuplicateBdAssignment(existing: List<BDAgencyAssignment>, agencyId: String, bdId: String): Boolean =
        existing.any { it.agencyId == agencyId && it.bdId == bdId && it.status == "ACTIVE" }

    fun canUserAccessAgency(
        userId: String,
        role: UserRole,
        agency: Agency,
        activeManagerAgencyIds: Set<String>,
        assignedBdAgencyIds: Set<String>,
        memberAgencyIds: Set<String>
    ): Boolean {
        if (role.isAdminRole) return true
        if (agency.ownerId == userId) return true
        if (agency.id in activeManagerAgencyIds) return true
        if (role == UserRole.BD && (agency.bdId == userId || agency.id in assignedBdAgencyIds)) return true
        if (agency.id in memberAgencyIds) return true
        return false
    }

    fun canPerform(
        role: UserRole,
        permission: BusinessPermission,
        isTargetAgencyOwner: Boolean = false,
        isTargetAgencyManager: Boolean = false,
        isAssignedBdForAgency: Boolean = false,
        hostApproved: Boolean = false
    ): Boolean = when (permission) {
        BusinessPermission.APPLY_HOST -> true
        BusinessPermission.APPLY_AGENCY -> true
        BusinessPermission.ACCESS_HOST_DASHBOARD -> hostApproved || role == UserRole.HOST || role.isAdminRole
        BusinessPermission.ACCESS_AGENCY_MEMBER -> role == UserRole.AGENCY_MEMBER || isTargetAgencyOwner || isTargetAgencyManager || role.isAdminRole
        BusinessPermission.MANAGE_OWN_AGENCY -> isTargetAgencyOwner || role.isAdminRole
        BusinessPermission.MANAGE_ASSIGNED_AGENCY_TASKS -> isTargetAgencyOwner || isTargetAgencyManager || role.isAdminRole
        BusinessPermission.TRANSFER_AGENCY_OWNERSHIP -> isTargetAgencyOwner || role.isSuperAdmin
        BusinessPermission.ACCESS_ASSIGNED_BD_AGENCY -> (role == UserRole.BD && isAssignedBdForAgency) || role.isAdminRole
        BusinessPermission.REVIEW_APPLICATIONS -> role.isAdminRole || isTargetAgencyOwner || isTargetAgencyManager
        BusinessPermission.ASSIGN_BD -> role.isAdminRole
        BusinessPermission.MODIFY_PLATFORM_FINANCE -> role.isSuperAdmin
        BusinessPermission.SUPER_ADMIN_SETTINGS -> role.isSuperAdmin
    }

    fun filterSafeManagerPermissions(requested: List<String>): List<String> =
        requested.map { it.trim().uppercase() }
            .filter { it.isNotBlank() && it !in MANAGER_FORBIDDEN_PERMISSIONS }
            .distinct()

    fun isValidApplicationTransition(currentStatus: String, nextStatus: String, isAdmin: Boolean): Boolean {
        val cur = currentStatus.uppercase()
        val next = nextStatus.uppercase()
        if (next !in HOST_APP_STATUSES) return false
        if (next == "SUSPENDED" || cur == "SUSPENDED") return isAdmin
        return when (cur) {
            "PENDING" -> next in setOf("UNDER_REVIEW", "APPROVED", "REJECTED")
            "UNDER_REVIEW" -> next in setOf("APPROVED", "REJECTED", "PENDING")
            "APPROVED" -> next == "SUSPENDED" && isAdmin
            "REJECTED" -> next == "UNDER_REVIEW" && isAdmin
            else -> false
        }
    }

    fun computeHostSummary(
        records: List<HostPerformance>,
        currentMonthKey: String
    ): HostAnalyticsSummary {
        val totalMinutes = records.sumOf { it.liveMinutes }
        val totalSessions = records.sumOf { it.sessionsCount }
        val totalGifts = records.sumOf { it.giftsReceivedCount }
        val totalCoins = records.sumOf { it.giftCoinsReceived }
        val monthly = records.filter { it.periodKey.startsWith(currentMonthKey) }
        val monthMinutes = monthly.sumOf { it.liveMinutes }
        val monthSessions = monthly.sumOf { it.sessionsCount }
        val activeDays = monthly.filter { it.sessionsCount > 0L || it.liveMinutes > 0L }.map { it.periodKey }.distinct().size
        return HostAnalyticsSummary(
            totalLiveHours = totalMinutes / 60.0,
            totalSessions = totalSessions,
            totalGiftsReceived = totalGifts,
            totalGiftCoins = totalCoins,
            monthlyLiveHours = monthMinutes / 60.0,
            monthlySessions = monthSessions,
            dailyActiveDays = activeDays
        )
    }

    fun computeAgencySummary(
        members: List<AgencyMember>,
        hostApps: List<HostApplication>,
        perfRecords: List<AgencyPerformance>,
        currentMonthKey: String
    ): AgencyAnalyticsSummary {
        val activeMembers = members.filter { it.status == "ACTIVE" }
        val pendingApps = hostApps.count { it.status.uppercase() in ACTIVE_APP_STATUSES }
        val monthly = perfRecords.filter { it.periodKey.startsWith(currentMonthKey) }
        return AgencyAnalyticsSummary(
            totalHosts = activeMembers.size.toLong(),
            activeHosts = activeMembers.count { it.activeThisMonth }.toLong(),
            pendingApplications = pendingApps.toLong(),
            totalRecruits = perfRecords.sumOf { it.recruitsCount },
            monthlyLiveHours = monthly.sumOf { it.totalLiveMinutes } / 60.0,
            monthlyGiftCoins = monthly.sumOf { it.totalGiftCoins }
        )
    }

    fun computeBdSummary(
        assignedAgencies: List<Agency>,
        agencyApps: List<AgencyApplication>,
        bdId: String,
        monthlyRecruits: Long
    ): BdAnalyticsSummary = BdAnalyticsSummary(
        assignedAgencies = assignedAgencies.size,
        totalAssignedHosts = assignedAgencies.sumOf { it.memberCount },
        activeAgencies = assignedAgencies.count { it.status == "ACTIVE" },
        recommendedApplications = agencyApps.count { it.recommendedByBdId == bdId },
        monthlyRecruits = monthlyRecruits
    )
}
