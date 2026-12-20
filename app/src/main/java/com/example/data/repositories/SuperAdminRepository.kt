package com.example.data.repositories

import android.content.Context
import com.example.R
import com.example.core.network.AdminUserActionRequest
import com.example.core.network.AssignRoleRequest
import com.example.core.network.BdStatusRequest
import com.example.core.network.BroadcastNotificationRequest
import com.example.core.network.LogExportRequest
import com.example.core.network.ReassignHostAgencyRequest
import com.example.core.network.ReverseTransactionRequest
import com.example.core.network.TransferAgencyOwnerRequest
import com.example.core.network.UnassignBdRequest
import com.example.core.network.UpdatePlatformSettingsRequest
import com.example.core.network.UpdateReportRequest
import com.example.core.network.VeloraBackendApi
import com.example.core.network.VeloraBackendClient
import com.example.data.models.AdminNotificationLog
import com.example.data.models.AdminRegistryEntry
import com.example.data.models.DataExportRecord
import com.example.data.models.ExtendedReport
import com.example.data.models.GiftTransaction
import com.example.data.models.HostProfile
import com.example.data.models.LiveRoom
import com.example.data.models.PlatformSettings
import com.example.data.models.StructuredAuditLog
import com.example.data.models.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Phase 5 Super Admin repository for platform-wide observability and server-verified
 * administrative operations. No direct client writes are performed for privileged data.
 */
class SuperAdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private suspend fun requireBearer(): Pair<VeloraBackendApi, String> {
        val api = VeloraBackendClient.create()
            ?: throw IllegalStateException("Admin backend API not configured (set VELORA_BACKEND_BASE_URL in Secrets).")
        val token = auth.currentUser?.getIdToken(false)?.await()?.token
            ?: throw IllegalStateException("Please authenticate again to verify admin session.")
        return api to "Bearer $token"
    }

    // --- READ OBSERVERS (Guarded by Firestore rules) ---
    fun observeAllUsersForAdmin(): Flow<List<UserProfile>> =
        db.collection("userProfiles")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observeAllRoomsForAdmin(): Flow<List<LiveRoom>> =
        db.collection("liveRooms")
            .snapshots()
            .map { snap ->
                snap.toObjects(LiveRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observeAllHostsForAdmin(): Flow<List<HostProfile>> =
        db.collection("hostProfiles")
            .snapshots()
            .map { snap ->
                snap.toObjects(HostProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.totalGiftCoins }
            }

    fun observeAllGiftTransactionsForAdmin(): Flow<List<GiftTransaction>> =
        db.collection("giftTransactions")
            .snapshots()
            .map { snap ->
                snap.toObjects(GiftTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observeExtendedReports(): Flow<List<ExtendedReport>> =
        db.collection("reports")
            .snapshots()
            .map { snap ->
                snap.toObjects(ExtendedReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observeStructuredAuditLogs(): Flow<List<StructuredAuditLog>> =
        db.collection("adminAuditLogs")
            .snapshots()
            .map { snap ->
                snap.toObjects(StructuredAuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observePlatformSettings(): Flow<PlatformSettings> =
        db.collection("platformSettings").document("global")
            .snapshots()
            .map {
                it.toObject(PlatformSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: PlatformSettings()
            }

    fun observeAdminNotifications(): Flow<List<AdminNotificationLog>> =
        db.collection("adminNotifications")
            .snapshots()
            .map { snap ->
                snap.toObjects(AdminNotificationLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observeDataExports(): Flow<List<DataExportRecord>> =
        db.collection("dataExports")
            .snapshots()
            .map { snap ->
                snap.toObjects(DataExportRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observeAdminRegistry(): Flow<List<AdminRegistryEntry>> =
        db.collection("admins")
            .snapshots()
            .map { snap ->
                snap.toObjects(AdminRegistryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    // --- SERVER-VERIFIED SUPER ADMIN MUTATIONS ---
    suspend fun assignRole(targetUserId: String, newRole: String, reason: String): Result<String> = try {
        val (api, bearer) = requireBearer()
        val res = api.assignRole(bearer, AssignRoleRequest(targetUserId.trim(), newRole.uppercase(), reason.trim()))
        if (res.success) Result.success(res.message) else Result.failure(IllegalStateException(res.message))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun performUserAction(targetUserId: String, action: String, reason: String): Result<String> = try {
        val (api, bearer) = requireBearer()
        val res = api.performUserAction(bearer, AdminUserActionRequest(targetUserId.trim(), action.uppercase(), reason.trim()))
        if (res.success) Result.success(res.message) else Result.failure(IllegalStateException(res.message))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun reverseTransaction(transactionId: String, reason: String): Result<String> = try {
        val (api, bearer) = requireBearer()
        val res = api.reverseTransaction(bearer, ReverseTransactionRequest(transactionId.trim(), reason.trim()))
        if (res.success) Result.success(res.message) else Result.failure(IllegalStateException(res.message))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateReport(
        reportId: String,
        status: String,
        investigationNotes: String,
        resolutionAction: String
    ): Result<String> = try {
        val (api, bearer) = requireBearer()
        val res = api.updateModerationReport(
            bearer,
            UpdateReportRequest(reportId.trim(), status.uppercase(), investigationNotes.trim(), resolutionAction.trim())
        )
        if (res.success) Result.success(res.message) else Result.failure(IllegalStateException(res.message))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun transferAgencyOwner(agencyId: String, newOwnerId: String, reason: String): Result<String> = try {
        val (api, bearer) = requireBearer()
        val res = api.transferAgencyOwner(bearer, TransferAgencyOwnerRequest(agencyId.trim(), newOwnerId.trim(), reason.trim()))
        if (res.success) Result.success(res.message) else Result.failure(IllegalStateException(res.message))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateBdStatus(bdUserId: String, status: String, reason: String): Result<String> = try {
        val (api, bearer) = requireBearer()
        val res = api.updateBdStatus(bearer, BdStatusRequest(bdUserId.trim(), status.uppercase(), reason.trim()))
        if (res.success) Result.success(res.message) else Result.failure(IllegalStateException(res.message))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun unassignBd(agencyId: String, bdUserId: String): Result<String> = try {
        val (api, bearer) = requireBearer()
        val res = api.unassignBd(bearer, UnassignBdRequest(agencyId.trim(), bdUserId.trim()))
        if (res.success) Result.success(res.message) else Result.failure(IllegalStateException(res.message))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun reassignHostAgency(hostUserId: String, agencyId: String, reason: String): Result<String> = try {
        val (api, bearer) = requireBearer()
        val res = api.reassignHostAgency(bearer, ReassignHostAgencyRequest(hostUserId.trim(), agencyId.trim(), reason.trim()))
        if (res.success) Result.success(res.message) else Result.failure(IllegalStateException(res.message))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updatePlatformSettings(settings: PlatformSettings): Result<String> = try {
        val (api, bearer) = requireBearer()
        val res = api.updatePlatformSettings(
            bearer,
            UpdatePlatformSettingsRequest(
                platformName = settings.platformName,
                appLogoUrl = settings.appLogoUrl,
                appDescription = settings.appDescription,
                supportEmail = settings.supportEmail,
                privacyPolicyUrl = settings.privacyPolicyUrl,
                termsUrl = settings.termsUrl,
                maintenanceMode = settings.maintenanceMode,
                registrationEnabled = settings.registrationEnabled,
                roomCreationEnabled = settings.roomCreationEnabled,
                giftsEnabled = settings.giftsEnabled,
                vipEnabled = settings.vipEnabled,
                coinPackagesEnabled = settings.coinPackagesEnabled,
                notificationsEnabled = settings.notificationsEnabled
            )
        )
        if (res.success) Result.success(res.message) else Result.failure(IllegalStateException(res.message))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun broadcastNotification(
        title: String,
        body: String,
        category: String,
        audienceType: String,
        targetRole: String,
        targetUserIds: List<String>
    ): Result<String> = try {
        val (api, bearer) = requireBearer()
        val res = api.broadcastNotification(
            bearer,
            BroadcastNotificationRequest(title.trim(), body.trim(), category, audienceType, targetRole, targetUserIds)
        )
        if (res.success) Result.success(res.message) else Result.failure(IllegalStateException(res.message))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun logDataExport(exportType: String, recordCount: Int): Result<String> = try {
        val (api, bearer) = requireBearer()
        val res = api.logDataExport(bearer, LogExportRequest(exportType, recordCount))
        if (res.success) Result.success(res.message) else Result.failure(IllegalStateException(res.message))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
