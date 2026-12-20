package com.example.data.models

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class HostProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val hostCode: String = "",
    val displayName: String = "",
    val username: String = "",
    val avatarUrl: String = "",
    val country: String = "Global",
    val language: String = "English",
    val agencyId: String = "",
    val agencyName: String = "",
    val status: String = "ACTIVE",
    val hostLevel: Long = 1L,
    val totalLiveMinutes: Long = 0L,
    val totalSessions: Long = 0L,
    val totalGiftsReceived: Long = 0L,
    val totalGiftCoins: Long = 0L,
    @ServerTimestamp val approvedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AgencyMember(
    @DocumentId val id: String = "",
    val agencyId: String = "",
    val agencyName: String = "",
    val userId: String = "",
    val displayName: String = "",
    val username: String = "",
    val avatarUrl: String = "",
    val hostCode: String = "",
    val memberRole: String = "HOST",
    val status: String = "ACTIVE",
    val activeThisMonth: Boolean = false,
    val liveMinutesThisMonth: Long = 0L,
    val giftsThisMonth: Long = 0L,
    val recruitedById: String = "",
    @ServerTimestamp val joinedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AgencyManager(
    @DocumentId val id: String = "",
    val agencyId: String = "",
    val agencyName: String = "",
    val userId: String = "",
    val displayName: String = "",
    val avatarUrl: String = "",
    val assignedByOwnerId: String = "",
    val permissions: List<String> = listOf("VIEW_HOSTS", "REVIEW_APPS", "RECRUIT", "VIEW_REPORTS", "MANAGE_TASKS"),
    val status: String = "ACTIVE",
    @ServerTimestamp val assignedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BusinessDeveloper(
    @DocumentId val id: String = "",
    val userId: String = "",
    val bdCode: String = "",
    val displayName: String = "",
    val avatarUrl: String = "",
    val country: String = "Global",
    val contactInfo: String = "",
    val status: String = "ACTIVE",
    val assignedAgenciesCount: Long = 0L,
    val totalRecruitedAgencies: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BDAgencyAssignment(
    @DocumentId val id: String = "",
    val bdId: String = "",
    val bdName: String = "",
    val agencyId: String = "",
    val agencyName: String = "",
    val assignedByAdminId: String = "",
    val status: String = "ACTIVE",
    @ServerTimestamp val assignedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RecruitmentRecord(
    @DocumentId val id: String = "",
    val agencyId: String = "",
    val recruiterId: String = "",
    val recruiterRole: String = "AGENCY_OWNER",
    val targetUserId: String = "",
    val targetName: String = "",
    val recruitType: String = "HOST",
    val status: String = "INVITED",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HostPerformance(
    @DocumentId val id: String = "",
    val hostId: String = "",
    val agencyId: String = "",
    val periodKey: String = "", // yyyy-MM or yyyy-MM-dd
    val liveMinutes: Long = 0L,
    val sessionsCount: Long = 0L,
    val giftsReceivedCount: Long = 0L,
    val giftCoinsReceived: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AgencyPerformance(
    @DocumentId val id: String = "",
    val agencyId: String = "",
    val periodKey: String = "", // yyyy-MM
    val totalHosts: Long = 0L,
    val activeHosts: Long = 0L,
    val recruitsCount: Long = 0L,
    val totalLiveMinutes: Long = 0L,
    val totalGiftCoins: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BusinessAnnouncement(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderRole: String = "ADMIN",
    val audienceType: String = "ALL_AGENCIES", // ALL_AGENCIES, AGENCY_HOSTS, BD_TO_AGENCY, ADMIN_TO_AGENCY
    val targetAgencyId: String = "",
    val title: String = "",
    val body: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BusinessAuditLog(
    @DocumentId val id: String = "",
    val actorId: String = "",
    val actorRole: String = "",
    val agencyId: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
