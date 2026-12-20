package com.example.core.common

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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AdminModule(val label: String) {
    DASHBOARD("Dashboard"),
    USERS("Users"),
    ROLES("Roles"),
    ROOMS("Rooms"),
    HOSTS("Hosts"),
    AGENCIES("Agencies"),
    BDS("BDs"),
    FINANCE("Finance"),
    GIFTS("Gifts"),
    VIP("VIP"),
    MODERATION("Moderation"),
    NOTIFICATIONS("Notify"),
    SETTINGS("Settings"),
    ANALYTICS("Analytics"),
    AUDIT("Audit"),
    EXPORTS("Exports"),
    PERMISSIONS("Matrix")
}

data class SuperAdminDashboardStats(
    val totalUsers: Int,
    val newUsersToday: Int,
    val activeUsers: Int,
    val onlineUsers: Int,
    val totalHosts: Int,
    val totalAgencies: Int,
    val totalBds: Int,
    val activeRooms: Int,
    val totalGiftsSent: Long,
    val coinTransactionsCount: Int,
    val pendingApplications: Int,
    val pendingReports: Int
)

data class EconomyAnalyticsBreakdown(
    val verifiedPurchasesCount: Int,
    val verifiedGrossLabelCount: Int,
    val totalCoinsCreditedFromPurchases: Long,
    val totalPromoCoinsCredited: Long,
    val totalVirtualCoinsSpentOnGifts: Long,
    val totalGiftTransactions: Int,
    val totalVipPurchases: Int
)

/**
 * Pure Kotlin helpers for Phase 5 Super Admin permissions matrix, real-data dashboard
 * & analytics aggregation, self-escalation prevention, session lock checks, and CSV export.
 */
object AdminLogic {
    const val ADMIN_SESSION_TIMEOUT_MS = 30L * 60L * 1000L // 30 minutes inactivity lock

    val REPORT_CATEGORIES = listOf(
        "HARASSMENT",
        "INAPPROPRIATE_CONTENT",
        "SPAM",
        "FRAUD",
        "IMPERSONATION",
        "ABUSIVE_BEHAVIOUR",
        "ROOM_VIOLATION",
        "MESSAGE_VIOLATION",
        "OTHER"
    )

    val REPORT_STATUSES = listOf("OPEN", "IN_REVIEW", "ESCALATED", "RESOLVED", "CLOSED")

    val NOTIFICATION_CATEGORIES = listOf("PLATFORM", "MAINTENANCE", "PROMO", "SYSTEM", "COMMUNITY")

    val ALL_ROLES = UserRole.entries

    /**
     * Exact permissions matrix separating SUPER_ADMIN, ADMIN, and MODERATOR access.
     */
    fun allowedModulesFor(role: UserRole): Set<AdminModule> = when (role) {
        UserRole.SUPER_ADMIN -> AdminModule.entries.toSet()
        UserRole.ADMIN -> setOf(
            AdminModule.DASHBOARD,
            AdminModule.USERS,
            AdminModule.ROOMS,
            AdminModule.HOSTS,
            AdminModule.AGENCIES,
            AdminModule.BDS,
            AdminModule.GIFTS,
            AdminModule.VIP,
            AdminModule.MODERATION,
            AdminModule.NOTIFICATIONS,
            AdminModule.ANALYTICS,
            AdminModule.AUDIT,
            AdminModule.PERMISSIONS
        )
        UserRole.MODERATOR -> setOf(
            AdminModule.DASHBOARD,
            AdminModule.ROOMS,
            AdminModule.MODERATION,
            AdminModule.PERMISSIONS
        )
        else -> emptySet()
    }

    fun canAccessAdminConsole(role: UserRole, isBootstrapAdmin: Boolean): Boolean =
        isBootstrapAdmin || role == UserRole.SUPER_ADMIN || role == UserRole.ADMIN || role == UserRole.MODERATOR

    fun canAssignRole(
        actorRole: UserRole,
        actorUid: String,
        targetUid: String,
        currentTargetRole: UserRole,
        newTargetRole: UserRole
    ): Pair<Boolean, String> {
        if (actorUid.isBlank() || targetUid.isBlank()) return false to "Invalid actor or target ID."
        if (actorUid == targetUid) return false to "Self-escalation or self-demotion is strictly prohibited."
        val isHighestChange = newTargetRole == UserRole.SUPER_ADMIN ||
            newTargetRole == UserRole.ADMIN ||
            currentTargetRole == UserRole.SUPER_ADMIN ||
            currentTargetRole == UserRole.ADMIN
        if (isHighestChange && actorRole != UserRole.SUPER_ADMIN) {
            return false to "Only a Super Administrator can grant or revoke Admin or Super Admin privileges."
        }
        if (actorRole != UserRole.SUPER_ADMIN && actorRole != UserRole.ADMIN) {
            return false to "You do not have permission to assign roles."
        }
        return true to "Authorized"
    }

    fun canReverseTransaction(actorRole: UserRole, originalType: String): Boolean {
        if (actorRole != UserRole.SUPER_ADMIN) return false
        return originalType.uppercase() !in setOf("REVERSAL", "COMPENSATING_CREDIT", "COMPENSATING_DEBIT")
    }

    fun isSessionExpired(lastActiveEpochMs: Long, nowEpochMs: Long): Boolean =
        lastActiveEpochMs <= 0L || (nowEpochMs - lastActiveEpochMs) > ADMIN_SESSION_TIMEOUT_MS

    fun computeDashboardStats(
        users: List<UserProfile>,
        hosts: List<HostProfile>,
        agencies: List<Agency>,
        bds: List<BusinessDeveloper>,
        rooms: List<LiveRoom>,
        giftTransactions: List<GiftTransaction>,
        walletTransactions: List<WalletTransaction>,
        hostApps: List<HostApplication>,
        agencyApps: List<AgencyApplication>,
        reports: List<ExtendedReport>,
        nowEpochMs: Long = System.currentTimeMillis()
    ): SuperAdminDashboardStats {
        val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowEpochMs))
        val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val newToday = users.count { u ->
            val ts = u.createdAt?.toDate() ?: return@count false
            dayFmt.format(ts) == todayKey
        }
        val activeUsers = users.count { it.profileVisible && it.onlineStatus != "offline" }
        val onlineUsers = users.count { it.onlineStatus == "online" || it.onlineStatus == "live" }
        val hostCount = maxOf(hosts.count { it.status == "ACTIVE" }, users.count { it.hostApproved || it.role == "HOST" })
        val totalGiftsQty = giftTransactions.sumOf { it.quantity }
        val pendingApps = hostApps.count { it.status in BusinessMath.ACTIVE_APP_STATUSES } +
            agencyApps.count { it.status in BusinessMath.ACTIVE_APP_STATUSES }
        val pendingReports = reports.count { it.status in setOf("OPEN", "IN_REVIEW", "ESCALATED") }

        return SuperAdminDashboardStats(
            totalUsers = users.size,
            newUsersToday = newToday,
            activeUsers = activeUsers,
            onlineUsers = onlineUsers,
            totalHosts = hostCount,
            totalAgencies = agencies.size,
            totalBds = bds.count { it.status == "ACTIVE" },
            activeRooms = rooms.count { it.status == "LIVE" },
            totalGiftsSent = totalGiftsQty,
            coinTransactionsCount = walletTransactions.size,
            pendingApplications = pendingApps,
            pendingReports = pendingReports
        )
    }

    /**
     * Strictly separates verified store purchases, promotional coin issuance, and virtual coin spending.
     * Never represents virtual coins spent as cash revenue.
     */
    fun computeEconomyBreakdown(
        purchases: List<PurchaseRecord>,
        walletTransactions: List<WalletTransaction>,
        giftTransactions: List<GiftTransaction>
    ): EconomyAnalyticsBreakdown {
        val verifiedPurchases = purchases.filter { it.status.uppercase() in setOf("VERIFIED", "COMPLETED") }
        val verifiedCoins = verifiedPurchases.sumOf { it.coinsCredited + it.bonusCredited }
        val promoCoins = walletTransactions
            .filter { it.type.uppercase() in setOf("PROMO_CREDIT", "DAILY_REWARD", "BONUS") && it.amount > 0L }
            .sumOf { it.amount }
        val giftCoinsSpent = giftTransactions.sumOf { it.totalCoins }
        val vipCount = verifiedPurchases.count { it.productType.uppercase() == "VIP" }
        return EconomyAnalyticsBreakdown(
            verifiedPurchasesCount = verifiedPurchases.size,
            verifiedGrossLabelCount = verifiedPurchases.count { it.amountLabel.isNotBlank() },
            totalCoinsCreditedFromPurchases = verifiedCoins,
            totalPromoCoinsCredited = promoCoins,
            totalVirtualCoinsSpentOnGifts = giftCoinsSpent,
            totalGiftTransactions = giftTransactions.size,
            totalVipPurchases = vipCount
        )
    }

    fun groupUsersByCountry(users: List<UserProfile>): List<Pair<String, Float>> =
        users.groupingBy { it.country.ifBlank { "Global" } }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(6)
            .map { it.key.take(10) to it.value.toFloat() }

    private fun csvEscape(value: String): String {
        val safe = value.replace("\r", " ").replace("\n", " ")
        return if (safe.contains(',') || safe.contains('"')) "\"${safe.replace("\"", "\"\"")}\"" else safe
    }

    fun exportUsersCsv(users: List<UserProfile>): String = buildString {
        appendLine("userId,numericId,username,displayName,country,role,vipTier,level,onlineStatus,profileVisible")
        users.forEach { u ->
            appendLine(
                listOf(
                    u.userId, u.numericId, u.username, u.displayName, u.country,
                    u.role, u.vipTier, u.level.toString(), u.onlineStatus, u.profileVisible.toString()
                ).joinToString(",") { csvEscape(it) }
            )
        }
    }

    fun exportAgenciesCsv(agencies: List<Agency>): String = buildString {
        appendLine("agencyId,agencyCode,name,ownerId,bdId,country,region,status,memberCount")
        agencies.forEach { a ->
            appendLine(
                listOf(
                    a.id, a.agencyCode, a.name, a.ownerId, a.bdId,
                    a.country, a.region, a.status, a.memberCount.toString()
                ).joinToString(",") { csvEscape(it) }
            )
        }
    }

    fun exportHostsCsv(hosts: List<HostProfile>): String = buildString {
        appendLine("userId,hostCode,displayName,agencyId,country,status,hostLevel,totalLiveMinutes,totalGiftsReceived,totalGiftCoins")
        hosts.forEach { h ->
            appendLine(
                listOf(
                    h.userId, h.hostCode, h.displayName, h.agencyId, h.country, h.status,
                    h.hostLevel.toString(), h.totalLiveMinutes.toString(), h.totalGiftsReceived.toString(), h.totalGiftCoins.toString()
                ).joinToString(",") { csvEscape(it) }
            )
        }
    }

    fun exportTransactionsCsv(txs: List<WalletTransaction>): String = buildString {
        appendLine("txId,userId,type,amount,previousBalance,newBalance,status,referenceId,channel")
        txs.forEach { t ->
            appendLine(
                listOf(
                    t.id, t.userId, t.type, t.amount.toString(), t.previousBalance.toString(),
                    t.newBalance.toString(), t.status, t.referenceId, t.channel
                ).joinToString(",") { csvEscape(it) }
            )
        }
    }

    fun exportReportsCsv(reports: List<ExtendedReport>): String = buildString {
        appendLine("reportId,targetType,targetId,category,reason,status,assignedModeratorId")
        reports.forEach { r ->
            appendLine(
                listOf(r.id, r.targetType, r.targetId, r.category, r.reason, r.status, r.assignedModeratorId)
                    .joinToString(",") { csvEscape(it) }
            )
        }
    }
}
