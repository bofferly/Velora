package com.example

import com.example.core.common.BusinessMath
import com.example.core.common.BusinessPermission
import com.example.core.common.UserRole
import com.example.data.models.Agency
import com.example.data.models.AgencyApplication
import com.example.data.models.AgencyManager
import com.example.data.models.AgencyMember
import com.example.data.models.AgencyPerformance
import com.example.data.models.BDAgencyAssignment
import com.example.data.models.HostApplication
import com.example.data.models.HostPerformance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BusinessEcosystemTest {

    @Test
    fun duplicatePendingHostApplication_isBlocked() {
        val apps = listOf(
            HostApplication(id = "a1", userId = "u1", status = "PENDING"),
            HostApplication(id = "a2", userId = "u2", status = "REJECTED")
        )
        assertTrue(BusinessMath.hasDuplicatePendingHostApplication(apps, "u1"))
        assertFalse(BusinessMath.hasDuplicatePendingHostApplication(apps, "u2"))
        val underReview = listOf(HostApplication(id = "a3", userId = "u3", status = "UNDER_REVIEW"))
        assertTrue(BusinessMath.hasDuplicatePendingHostApplication(underReview, "u3"))
    }

    @Test
    fun duplicatePendingAgencyApplication_isBlocked() {
        val apps = listOf(
            AgencyApplication(id = "g1", ownerId = "o1", status = "PENDING"),
            AgencyApplication(id = "g2", ownerId = "o2", status = "APPROVED")
        )
        assertTrue(BusinessMath.hasDuplicatePendingAgencyApplication(apps, "o1"))
        assertFalse(BusinessMath.hasDuplicatePendingAgencyApplication(apps, "o2"))
    }

    @Test
    fun duplicateActiveAssignments_areDetected() {
        val members = listOf(AgencyMember(agencyId = "ag1", userId = "u1", status = "ACTIVE"))
        assertTrue(BusinessMath.hasDuplicateAgencyMember(members, "ag1", "u1"))
        assertFalse(BusinessMath.hasDuplicateAgencyMember(members, "ag1", "u2"))

        val managers = listOf(AgencyManager(agencyId = "ag1", userId = "m1", status = "ACTIVE"))
        assertTrue(BusinessMath.hasDuplicateManager(managers, "ag1", "m1"))
        assertFalse(BusinessMath.hasDuplicateManager(managers, "ag2", "m1"))

        val bdAssign = listOf(BDAgencyAssignment(agencyId = "ag1", bdId = "b1", status = "ACTIVE"))
        assertTrue(BusinessMath.hasDuplicateBdAssignment(bdAssign, "ag1", "b1"))
        assertFalse(BusinessMath.hasDuplicateBdAssignment(bdAssign, "ag1", "b2"))
    }

    @Test
    fun managerForbiddenPermissions_areStripped() {
        val requested = listOf(
            "view_hosts",
            "REVIEW_APPS",
            "TRANSFER_OWNERSHIP",
            "SUPER_ADMIN_SETTINGS",
            "ACCESS_OTHER_AGENCIES",
            "MODIFY_PLATFORM_FINANCE",
            "recruit",
            "RECRUIT"
        )
        val filtered = BusinessMath.filterSafeManagerPermissions(requested)
        assertEquals(listOf("VIEW_HOSTS", "REVIEW_APPS", "RECRUIT"), filtered)
    }

    @Test
    fun rbacPermissionMatrix_enforcesStrictBoundaries() {
        // Normal user cannot review apps or assign BDs or edit platform finance
        assertFalse(BusinessMath.canPerform(UserRole.USER, BusinessPermission.REVIEW_APPLICATIONS))
        assertFalse(BusinessMath.canPerform(UserRole.USER, BusinessPermission.ASSIGN_BD))
        assertFalse(BusinessMath.canPerform(UserRole.USER, BusinessPermission.MODIFY_PLATFORM_FINANCE))

        // Approved host can access host dashboard
        assertTrue(BusinessMath.canPerform(UserRole.HOST, BusinessPermission.ACCESS_HOST_DASHBOARD, hostApproved = true))
        assertFalse(BusinessMath.canPerform(UserRole.USER, BusinessPermission.ACCESS_HOST_DASHBOARD, hostApproved = false))

        // Agency owner manages own agency and can transfer ownership, not platform finance
        assertTrue(BusinessMath.canPerform(UserRole.AGENCY_OWNER, BusinessPermission.MANAGE_OWN_AGENCY, isTargetAgencyOwner = true))
        assertTrue(BusinessMath.canPerform(UserRole.AGENCY_OWNER, BusinessPermission.TRANSFER_AGENCY_OWNERSHIP, isTargetAgencyOwner = true))
        assertFalse(BusinessMath.canPerform(UserRole.AGENCY_OWNER, BusinessPermission.MODIFY_PLATFORM_FINANCE, isTargetAgencyOwner = true))

        // Agency manager can review apps and manage tasks, NOT transfer ownership or manage own agency
        assertTrue(BusinessMath.canPerform(UserRole.AGENCY_MANAGER, BusinessPermission.REVIEW_APPLICATIONS, isTargetAgencyManager = true))
        assertTrue(BusinessMath.canPerform(UserRole.AGENCY_MANAGER, BusinessPermission.MANAGE_ASSIGNED_AGENCY_TASKS, isTargetAgencyManager = true))
        assertFalse(BusinessMath.canPerform(UserRole.AGENCY_MANAGER, BusinessPermission.TRANSFER_AGENCY_OWNERSHIP, isTargetAgencyManager = true))
        assertFalse(BusinessMath.canPerform(UserRole.AGENCY_MANAGER, BusinessPermission.MANAGE_OWN_AGENCY, isTargetAgencyManager = true))

        // BD accesses only assigned agency
        assertTrue(BusinessMath.canPerform(UserRole.BD, BusinessPermission.ACCESS_ASSIGNED_BD_AGENCY, isAssignedBdForAgency = true))
        assertFalse(BusinessMath.canPerform(UserRole.BD, BusinessPermission.ACCESS_ASSIGNED_BD_AGENCY, isAssignedBdForAgency = false))

        // Super admin has finance and settings access
        assertTrue(BusinessMath.canPerform(UserRole.SUPER_ADMIN, BusinessPermission.MODIFY_PLATFORM_FINANCE))
        assertTrue(BusinessMath.canPerform(UserRole.SUPER_ADMIN, BusinessPermission.SUPER_ADMIN_SETTINGS))
        assertFalse(BusinessMath.canPerform(UserRole.ADMIN, BusinessPermission.SUPER_ADMIN_SETTINGS))
    }

    @Test
    fun agencyAccessScoping_blocksUnrelatedUsers() {
        val ag = Agency(id = "ag1", ownerId = "owner1", bdId = "bd1", name = "Starlight")
        assertTrue(BusinessMath.canUserAccessAgency("owner1", UserRole.AGENCY_OWNER, ag, emptySet(), emptySet(), emptySet()))
        assertTrue(BusinessMath.canUserAccessAgency("mgr1", UserRole.AGENCY_MANAGER, ag, setOf("ag1"), emptySet(), emptySet()))
        assertTrue(BusinessMath.canUserAccessAgency("bd1", UserRole.BD, ag, emptySet(), setOf("ag1"), emptySet()))
        assertTrue(BusinessMath.canUserAccessAgency("mem1", UserRole.HOST, ag, emptySet(), emptySet(), setOf("ag1")))
        assertFalse(BusinessMath.canUserAccessAgency("stranger", UserRole.USER, ag, emptySet(), emptySet(), emptySet()))
        assertFalse(BusinessMath.canUserAccessAgency("otherBd", UserRole.BD, ag, emptySet(), setOf("ag999"), emptySet()))
    }

    @Test
    fun applicationStatusTransitions_respectAdminOnlySuspensionAndReopen() {
        assertTrue(BusinessMath.isValidApplicationTransition("PENDING", "UNDER_REVIEW", isAdmin = false))
        assertTrue(BusinessMath.isValidApplicationTransition("PENDING", "APPROVED", isAdmin = false))
        assertTrue(BusinessMath.isValidApplicationTransition("UNDER_REVIEW", "REJECTED", isAdmin = false))
        assertFalse(BusinessMath.isValidApplicationTransition("PENDING", "SUSPENDED", isAdmin = false))
        assertTrue(BusinessMath.isValidApplicationTransition("APPROVED", "SUSPENDED", isAdmin = true))
        assertFalse(BusinessMath.isValidApplicationTransition("APPROVED", "SUSPENDED", isAdmin = false))
        assertFalse(BusinessMath.isValidApplicationTransition("REJECTED", "UNDER_REVIEW", isAdmin = false))
        assertTrue(BusinessMath.isValidApplicationTransition("REJECTED", "UNDER_REVIEW", isAdmin = true))
    }

    @Test
    fun realDataAnalyticsAggregation_computesAccurateTotalsAndHandlesEmpty() {
        val emptyHost = BusinessMath.computeHostSummary(emptyList(), "2026-12")
        assertEquals(0.0, emptyHost.totalLiveHours, 0.001)
        assertEquals(0L, emptyHost.totalGiftCoins)

        val hostRecords = listOf(
            HostPerformance(hostId = "h1", periodKey = "2026-11-28", liveMinutes = 120, sessionsCount = 2, giftsReceivedCount = 5, giftCoinsReceived = 1500),
            HostPerformance(hostId = "h1", periodKey = "2026-12-03", liveMinutes = 90, sessionsCount = 1, giftsReceivedCount = 3, giftCoinsReceived = 900),
            HostPerformance(hostId = "h1", periodKey = "2026-12-10", liveMinutes = 30, sessionsCount = 1, giftsReceivedCount = 2, giftCoinsReceived = 600)
        )
        val hs = BusinessMath.computeHostSummary(hostRecords, "2026-12")
        assertEquals(4.0, hs.totalLiveHours, 0.001)
        assertEquals(4L, hs.totalSessions)
        assertEquals(10L, hs.totalGiftsReceived)
        assertEquals(3000L, hs.totalGiftCoins)
        assertEquals(2.0, hs.monthlyLiveHours, 0.001)
        assertEquals(2L, hs.monthlySessions)
        assertEquals(2, hs.dailyActiveDays)

        val agSummary = BusinessMath.computeAgencySummary(
            members = listOf(
                AgencyMember(agencyId = "a1", userId = "u1", status = "ACTIVE", activeThisMonth = true),
                AgencyMember(agencyId = "a1", userId = "u2", status = "ACTIVE", activeThisMonth = false),
                AgencyMember(agencyId = "a1", userId = "u3", status = "REMOVED", activeThisMonth = true)
            ),
            hostApps = listOf(
                HostApplication(id = "p1", status = "PENDING"),
                HostApplication(id = "p2", status = "UNDER_REVIEW"),
                HostApplication(id = "p3", status = "APPROVED")
            ),
            perfRecords = listOf(
                AgencyPerformance(agencyId = "a1", periodKey = "2026-12", recruitsCount = 4, totalLiveMinutes = 300, totalGiftCoins = 12000)
            ),
            currentMonthKey = "2026-12"
        )
        assertEquals(2L, agSummary.totalHosts)
        assertEquals(1L, agSummary.activeHosts)
        assertEquals(2L, agSummary.pendingApplications)
        assertEquals(4L, agSummary.totalRecruits)
        assertEquals(5.0, agSummary.monthlyLiveHours, 0.001)
        assertEquals(12000L, agSummary.monthlyGiftCoins)

        val bdSummary = BusinessMath.computeBdSummary(
            assignedAgencies = listOf(
                Agency(id = "a1", status = "ACTIVE", memberCount = 12),
                Agency(id = "a2", status = "SUSPENDED", memberCount = 5)
            ),
            agencyApps = listOf(
                AgencyApplication(id = "x1", recommendedByBdId = "bd1"),
                AgencyApplication(id = "x2", recommendedByBdId = "bd2")
            ),
            bdId = "bd1",
            monthlyRecruits = 1L
        )
        assertEquals(2, bdSummary.assignedAgencies)
        assertEquals(17L, bdSummary.totalAssignedHosts)
        assertEquals(1, bdSummary.activeAgencies)
        assertEquals(1, bdSummary.recommendedApplications)
        assertEquals(1L, bdSummary.monthlyRecruits)
    }

    @Test
    fun businessCodeGenerator_formatsPrefixedSixCharIds() {
        val agCode = BusinessMath.generateBusinessCode("AG", "velora_owner_abc")
        val bdCode = BusinessMath.generateBusinessCode("BD", "x1")
        assertTrue(agCode.startsWith("AG") && agCode.length == 8)
        assertTrue(bdCode.startsWith("BD") && bdCode.length == 8)
    }
}
