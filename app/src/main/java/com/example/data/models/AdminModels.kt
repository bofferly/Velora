package com.example.data.models

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class PlatformSettings(
    @DocumentId val id: String = "global",
    val platformName: String = "Velora",
    val appLogoUrl: String = "",
    val appDescription: String = "Live Voice. Luminous Nights.",
    val supportEmail: String = "",
    val privacyPolicyUrl: String = "",
    val termsUrl: String = "",
    val maintenanceMode: Boolean = false,
    val registrationEnabled: Boolean = true,
    val roomCreationEnabled: Boolean = true,
    val giftsEnabled: Boolean = true,
    val vipEnabled: Boolean = true,
    val coinPackagesEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminNotificationLog(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "PLATFORM", // PLATFORM, MAINTENANCE, PROMO, SYSTEM, COMMUNITY
    val audienceType: String = "ALL_USERS", // ALL_USERS, ROLE, SELECTED_USERS
    val targetRole: String = "",
    val targetUserIds: List<String> = emptyList(),
    val scheduledFor: Timestamp? = null,
    val status: String = "SENT", // SENT, SCHEDULED, FAILED
    val recipientCount: Long = 0L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DataExportRecord(
    @DocumentId val id: String = "",
    val requestedBy: String = "",
    val exportType: String = "", // USERS, AGENCIES, HOSTS, TRANSACTIONS, REPORTS
    val recordCount: Long = 0L,
    val privacyLevel: String = "REDACTED",
    val status: String = "COMPLETED",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminRegistryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "ADMIN", // MODERATOR, ADMIN, SUPER_ADMIN
    val email: String = "",
    val displayName: String = "",
    val status: String = "ACTIVE",
    val mfaRequired: Boolean = false,
    val grantedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StructuredAuditLog(
    @DocumentId val id: String = "",
    val adminId: String = "",
    val adminRole: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val previousState: String = "",
    val newState: String = "",
    val reason: String = "",
    val result: String = "SUCCESS",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExtendedReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetId: String = "",
    val targetType: String = "USER",
    val category: String = "OTHER",
    val reason: String = "",
    val details: String = "",
    val status: String = "OPEN", // OPEN, IN_REVIEW, ESCALATED, RESOLVED, CLOSED
    val investigationNotes: String = "",
    val assignedModeratorId: String = "",
    val resolutionAction: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
