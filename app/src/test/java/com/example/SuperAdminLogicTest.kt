package com.example

import com.example.core.common.AdminLogic
import com.example.core.common.AdminModule
import com.example.core.common.UserRole
import com.example.data.models.Agency
import com.example.data.models.AgencyApplication
import com.example.data.models.BusinessDeveloper
import com.example.data.models.ExtendedReport
import com.example.data.models.GiftTransaction
import com.example.data.models.HostApplication
import com.example.data.models.HostProfile
import com.example.data.models.LiveRoom
import com.example.data.models.PurchaseRecord
import com.example.data.models.UserProfile
import com.example.data.models.WalletTransaction
import com.google.firebase.Timestamp
import java.util.Date
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SuperAdminLogicTest {

    @Test
    fun permissionsMatrix_scopesModulesStrictlyByRole() {
        assertEquals(AdminModule.entries.toSet(), AdminLogic.allowedModulesFor(UserRole.SUPER_ADMIN))

        val adminMods = AdminLogic.allowedModulesFor(UserRole.ADMIN)
        assertTrue(AdminModule.USERS in adminMods)
        assertTrue(AdminModule.MODERATION in adminMods)
        assertFalse(AdminModule.ROLES in adminMods)
        assertFalse(AdminModule.FINANCE in adminMods)
        assertFalse(AdminModule.SETTINGS in adminMods)
        assertFalse(AdminModule.EXPORTS in adminMods)

        val modMods = AdminLogic.allowedModulesFor(UserRole.MODERATOR)
        assertEquals(
            setOf(AdminModule.DASHBOARD, AdminModule.ROOMS, AdminModule.MODERATION, AdminModule.PERMISSIONS),
            modMods
        )

        assertTrue(AdminLogic.allowedModulesFor(UserRole.USER).isEmpty())
        assertTrue(AdminLogic.allowedModulesFor(UserRole.HOST).isEmpty())
        assertTrue(AdminLogic.allowedModulesFor(UserRole.AGENCY_OWNER).isEmpty())
        assertTrue(AdminLogic.allowedModulesFor(UserRole.BD).isEmpty())
    }

    @Test
    fun canAccessAdminConsole_allowsOnlyStaffOrBootstrap() {
        assertTrue(AdminLogic.canAccessAdminConsole(UserRole.SUPER_ADMIN, false))
        assertTrue(AdminLogic.canAccessAdminConsole(UserRole.ADMIN, false))
        assertTrue(AdminLogic.canAccessAdminConsole(UserRole.MODERATOR, false))
        assertTrue(AdminLogic.canAccessAdminConsole(UserRole.USER, true))
        assertFalse(AdminLogic.canAccessAdminConsole(UserRole.USER, false))
        assertFalse(AdminLogic.canAccessAdminConsole(UserRole.HOST, false))
        assertFalse(AdminLogic.canAccessAdminConsole(UserRole.BD, false))
    }

    @Test
    fun canAssignRole_blocksSelfEscalationAndNonSuperAdminHighPrivileges() {
        assertFalse(AdminLogic.canAssignRole(UserRole.SUPER_ADMIN, "u1", "u1", UserRole.ADMIN, UserRole.SUPER_ADMIN).first)
        assertFalse(AdminLogic.canAssignRole(UserRole.ADMIN, "a1", "u2", UserRole.USER, UserRole.ADMIN).first)
        assertFalse(AdminLogic.canAssignRole(UserRole.ADMIN, "a1", "u2", UserRole.ADMIN, UserRole.USER).first)
        assertFalse(AdminLogic.canAssignRole(UserRole.MODERATOR, "m1", "u2", UserRole.USER, UserRole.HOST).first)

        assertTrue(AdminLogic.canAssignRole(UserRole.ADMIN, "a1", "u2", UserRole.USER, UserRole.HOST).first)
        assertTrue(AdminLogic.canAssignRole(UserRole.SUPER_ADMIN, "s1", "u2", UserRole.USER, UserRole.ADMIN).first)
        assertTrue(AdminLogic.canAssignRole(UserRole.SUPER_ADMIN, "s1", "u2", UserRole.USER, UserRole.SUPER_ADMIN).first)
    }

    @Test
    fun canReverseTransaction_restrictsToSuperAdminAndBlocksDoubleReversal() {
        assertTrue(AdminLogic.canReverseTransaction(UserRole.SUPER_ADMIN, "PURCHASE"))
        assertTrue(AdminLogic.canReverseTransaction(UserRole.SUPER_ADMIN, "GIFT_SENT"))
        assertFalse(AdminLogic.canReverseTransaction(UserRole.SUPER_ADMIN, "REVERSAL"))
        assertFalse(AdminLogic.canReverseTransaction(UserRole.SUPER_ADMIN, "COMPENSATING_CREDIT"))
        assertFalse(AdminLogic.canReverseTransaction(UserRole.ADMIN, "PURCHASE"))
        assertFalse(AdminLogic.canReverseTransaction(UserRole.MODERATOR, "PURCHASE"))
    }

    @Test
    fun isSessionExpired_enforcesThirtyMinuteTimeout() {
        val now = 1_000_000_000L
        assertTrue(AdminLogic.isSessionExpired(0L, now))
        assertFalse(AdminLogic.isSessionExpired(now - 10_000L, now))
        assertFalse(AdminLogic.isSessionExpired(now - AdminLogic.ADMIN_SESSION_TIMEOUT_MS, now))
        assertTrue(AdminLogic.isSessionExpired(now - AdminLogic.ADMIN_SESSION_TIMEOUT_MS - 1L, now))
    }

    @Test
    fun computeDashboardStats_aggregatesAllTwelveMetricsAccurately() {
        val now = 1_750_000_000_000L
        val todayTs = Timestamp(Date(now))
        val users = listOf(
            UserProfile(userId = "u1", onlineStatus = "online", profileVisible = true, hostApproved = true, role = "HOST", country = "UAE", createdAt = todayTs),
            UserProfile(userId = "u2", onlineStatus = "offline", profileVisible = true, role = "USER", country = "UK"),
            UserProfile(userId = "u3", onlineStatus = "live", profileVisible = false, role = "USER", country = "UAE")
        )
        val hosts = listOf(HostProfile(userId = "u1", status = "ACTIVE"))
        val agencies = listOf(Agency(id = "ag1", status = "ACTIVE"), Agency(id = "ag2", status = "SUSPENDED"))
        val bds = listOf(BusinessDeveloper(userId = "b1", status = "ACTIVE"), BusinessDeveloper(userId = "b2", status = "SUSPENDED"))
        val rooms = listOf(LiveRoom(id = "r1", status = "LIVE"), LiveRoom(id = "r2", status = "CLOSED"))
        val gifts = listOf(GiftTransaction(id = "g1", quantity = 3L, totalCoins = 300L), GiftTransaction(id = "g2", quantity = 2L, totalCoins = 200L))
        val txs = listOf(WalletTransaction(id = "t1", amount = 500L))
        val hostApps = listOf(HostApplication(id = "ha1", status = "PENDING"), HostApplication(id = "ha2", status = "APPROVED"))
        val agencyApps = listOf(AgencyApplication(id = "aa1", status = "UNDER_REVIEW"))
        val reports = listOf(ExtendedReport(id = "rp1", status = "OPEN"), ExtendedReport(id = "rp2", status = "ESCALATED"), ExtendedReport(id = "rp3", status = "RESOLVED"))

        val stats = AdminLogic.computeDashboardStats(
            users, hosts, agencies, bds, rooms, gifts, txs, hostApps, agencyApps, reports, now
        )

        assertEquals(3, stats.totalUsers)
        assertEquals(1, stats.newUsersToday)
        assertEquals(1, stats.activeUsers)
        assertEquals(2, stats.onlineUsers)
        assertEquals(1, stats.totalHosts)
        assertEquals(2, stats.totalAgencies)
        assertEquals(1, stats.totalBds)
        assertEquals(1, stats.activeRooms)
        assertEquals(5L, stats.totalGiftsSent)
        assertEquals(1, stats.coinTransactionsCount)
        assertEquals(2, stats.pendingApplications)
        assertEquals(2, stats.pendingReports)
    }

    @Test
    fun computeEconomyBreakdown_separatesPurchasesPromoAndVirtualSpend() {
        val purchases = listOf(
            PurchaseRecord(id = "p1", productType = "COINS", status = "VERIFIED", coinsCredited = 1000L, bonusCredited = 100L, amountLabel = "$9.99"),
            PurchaseRecord(id = "p2", productType = "VIP", status = "COMPLETED", coinsCredited = 0L, bonusCredited = 0L, amountLabel = "$4.99"),
            PurchaseRecord(id = "p3", productType = "COINS", status = "PENDING", coinsCredited = 5000L, bonusCredited = 0L)
        )
        val txs = listOf(
            WalletTransaction(id = "t1", type = "PROMO_CREDIT", amount = 250L),
            WalletTransaction(id = "t2", type = "DAILY_REWARD", amount = 50L),
            WalletTransaction(id = "t3", type = "GIFT_SENT", amount = -300L)
        )
        val gifts = listOf(GiftTransaction(id = "g1", quantity = 1L, totalCoins = 300L))

        val b = AdminLogic.computeEconomyBreakdown(purchases, txs, gifts)
        assertEquals(2, b.verifiedPurchasesCount)
        assertEquals(2, b.verifiedGrossLabelCount)
        assertEquals(1100L, b.totalCoinsCreditedFromPurchases)
        assertEquals(300L, b.totalPromoCoinsCredited)
        assertEquals(300L, b.totalVirtualCoinsSpentOnGifts)
        assertEquals(1, b.totalGiftTransactions)
        assertEquals(1, b.totalVipPurchases)
    }

    @Test
    fun csvExports_escapeCommasAndQuotesAndRedactPii() {
        val users = listOf(
            UserProfile(userId = "u1", numericId = "1001", username = "luna", displayName = "Luna, \"Star\"", country = "UAE", role = "HOST")
        )
        val csv = AdminLogic.exportUsersCsv(users)
        val lines = csv.trim().lines()
        assertFalse(lines[0].contains("email", ignoreCase = true))
        assertFalse(lines[0].contains("password", ignoreCase = true))
        assertTrue(lines[1].contains("\"Luna, \"\"Star\"\"\""))

        val grouped = AdminLogic.groupUsersByCountry(
            listOf(UserProfile(country = "UAE"), UserProfile(country = "UAE"), UserProfile(country = "UK"), UserProfile(country = ""))
        )
        assertEquals("UAE" to 2f, grouped.first())
        assertEquals(3, grouped.size)
    }
}
