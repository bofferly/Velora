package com.example.core.network

import com.example.BuildConfig
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

/**
 * Trusted server-side integration boundary for privileged operations that MUST NOT
 * run directly on Android clients:
 *  - LiveKit WebRTC access token issuance (keeps LiveKit API key/secret server-side)
 *  - Private room password hash verification
 *  - Google Play Billing purchase verification & coin credit
 *  - Atomic virtual gift deduction & broadcast
 *  - Daily reward claim verification
 */
@JsonClass(generateAdapter = true)
data class LiveKitTokenRequest(
    val roomId: String,
    val roomName: String,
    val password: String = ""
)

@JsonClass(generateAdapter = true)
data class LiveKitTokenResponse(
    val serverUrl: String,
    val token: String,
    val expiresAtEpochSec: Long,
    val canPublish: Boolean = false
)

@JsonClass(generateAdapter = true)
data class VerifyRoomAccessRequest(
    val roomId: String,
    val password: String = ""
)

@JsonClass(generateAdapter = true)
data class VerifyRoomAccessResponse(
    val allowed: Boolean,
    val message: String
)

@JsonClass(generateAdapter = true)
data class VerifyPurchaseRequest(
    val productId: String,
    val purchaseToken: String,
    val orderId: String
)

@JsonClass(generateAdapter = true)
data class SendGiftRequest(
    val roomId: String,
    val giftId: String,
    val recipientId: String,
    val quantity: Int,
    val idempotencyKey: String
)

@JsonClass(generateAdapter = true)
data class ClaimRewardRequest(
    val taskId: String,
    val idempotencyKey: String
)

@JsonClass(generateAdapter = true)
data class InitiatePurchaseRequest(
    val packageId: String
)

@JsonClass(generateAdapter = true)
data class InitiatePurchaseResponse(
    val success: Boolean,
    val purchaseRecordId: String = "",
    val playProductId: String = "",
    val coins: Long = 0L,
    val bonusCoins: Long = 0L
)

@JsonClass(generateAdapter = true)
data class RedeemVipRequest(
    val packageId: String,
    val idempotencyKey: String
)

@JsonClass(generateAdapter = true)
data class AdminWalletAdjustRequest(
    val targetUserId: String,
    val amount: Long,
    val reason: String,
    val idempotencyKey: String
)

@JsonClass(generateAdapter = true)
data class PromoTransferRequest(
    val targetUserId: String,
    val campaignId: String = "",
    val amount: Long,
    val reason: String
)

@JsonClass(generateAdapter = true)
data class ReconcileWalletRequest(
    val targetUserId: String
)

@JsonClass(generateAdapter = true)
data class ReconcileWalletResponse(
    val success: Boolean,
    val matches: Boolean = true,
    val storedBalance: Long = 0L,
    val computedBalance: Long = 0L,
    val message: String = ""
)

@JsonClass(generateAdapter = true)
data class BackendActionResponse(
    val success: Boolean,
    val message: String,
    val newBalance: Long? = null
)

@JsonClass(generateAdapter = true)
data class ReviewBusinessAppRequest(
    val applicationId: String,
    val decision: String,
    val rejectionReason: String = ""
)

@JsonClass(generateAdapter = true)
data class AgencyRecruitRequest(
    val agencyId: String,
    val targetUserId: String,
    val note: String = ""
)

@JsonClass(generateAdapter = true)
data class AgencyRemoveMemberRequest(
    val agencyId: String,
    val targetUserId: String,
    val reason: String = ""
)

@JsonClass(generateAdapter = true)
data class AssignAgencyManagerRequest(
    val agencyId: String,
    val targetUserId: String,
    val permissions: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class RevokeAgencyManagerRequest(
    val agencyId: String,
    val targetUserId: String
)

@JsonClass(generateAdapter = true)
data class RegisterBdRequest(
    val targetUserId: String,
    val country: String = "Global",
    val contactInfo: String = ""
)

@JsonClass(generateAdapter = true)
data class AssignBdRequest(
    val agencyId: String,
    val bdUserId: String
)

@JsonClass(generateAdapter = true)
data class SuspendAgencyRequest(
    val agencyId: String,
    val suspend: Boolean = true,
    val reason: String = ""
)

@JsonClass(generateAdapter = true)
data class RestoreAccountRequest(
    val targetUserId: String,
    val agencyId: String = ""
)

@JsonClass(generateAdapter = true)
data class SendBusinessAnnouncementRequest(
    val audienceType: String = "AGENCY_HOSTS",
    val targetAgencyId: String = "",
    val title: String,
    val body: String
)

// --- Phase 5 Super Admin DTOs ---
@JsonClass(generateAdapter = true)
data class AssignRoleRequest(
    val targetUserId: String,
    val newRole: String,
    val reason: String
)

@JsonClass(generateAdapter = true)
data class AdminUserActionRequest(
    val targetUserId: String,
    val action: String,
    val reason: String
)

@JsonClass(generateAdapter = true)
data class ReverseTransactionRequest(
    val transactionId: String,
    val reason: String
)

@JsonClass(generateAdapter = true)
data class UpdateReportRequest(
    val reportId: String,
    val status: String,
    val investigationNotes: String = "",
    val resolutionAction: String = ""
)

@JsonClass(generateAdapter = true)
data class TransferAgencyOwnerRequest(
    val agencyId: String,
    val newOwnerId: String,
    val reason: String
)

@JsonClass(generateAdapter = true)
data class BdStatusRequest(
    val bdUserId: String,
    val status: String,
    val reason: String = ""
)

@JsonClass(generateAdapter = true)
data class UnassignBdRequest(
    val agencyId: String,
    val bdUserId: String
)

@JsonClass(generateAdapter = true)
data class ReassignHostAgencyRequest(
    val hostUserId: String,
    val agencyId: String = "",
    val reason: String = ""
)

@JsonClass(generateAdapter = true)
data class UpdatePlatformSettingsRequest(
    val platformName: String,
    val appLogoUrl: String = "",
    val appDescription: String = "",
    val supportEmail: String = "",
    val privacyPolicyUrl: String = "",
    val termsUrl: String = "",
    val maintenanceMode: Boolean = false,
    val registrationEnabled: Boolean = true,
    val roomCreationEnabled: Boolean = true,
    val giftsEnabled: Boolean = true,
    val vipEnabled: Boolean = true,
    val coinPackagesEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true
)

@JsonClass(generateAdapter = true)
data class BroadcastNotificationRequest(
    val title: String,
    val body: String,
    val category: String = "PLATFORM",
    val audienceType: String = "ALL_USERS",
    val targetRole: String = "",
    val targetUserIds: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class LogExportRequest(
    val exportType: String,
    val recordCount: Int
)

interface VeloraBackendApi {
    @POST("rooms/verify-access")
    suspend fun verifyRoomAccess(
        @Header("Authorization") bearerToken: String,
        @Body body: VerifyRoomAccessRequest
    ): VerifyRoomAccessResponse

    @POST("livekit/token")
    suspend fun fetchLiveKitToken(
        @Header("Authorization") bearerToken: String,
        @Body body: LiveKitTokenRequest
    ): LiveKitTokenResponse

    @POST("billing/purchase")
    suspend fun initiateCoinPurchase(
        @Header("Authorization") bearerToken: String,
        @Body body: InitiatePurchaseRequest
    ): InitiatePurchaseResponse

    @POST("billing/verify")
    suspend fun verifyCoinPurchase(
        @Header("Authorization") bearerToken: String,
        @Body body: VerifyPurchaseRequest
    ): BackendActionResponse

    @POST("billing/verify-vip")
    suspend fun verifyVipSubscription(
        @Header("Authorization") bearerToken: String,
        @Body body: VerifyPurchaseRequest
    ): BackendActionResponse

    @POST("vip/redeem")
    suspend fun redeemVipWithCoins(
        @Header("Authorization") bearerToken: String,
        @Body body: RedeemVipRequest
    ): BackendActionResponse

    @POST("gifts/send")
    suspend fun sendGift(
        @Header("Authorization") bearerToken: String,
        @Body body: SendGiftRequest
    ): BackendActionResponse

    @POST("rewards/claim")
    suspend fun claimDailyReward(
        @Header("Authorization") bearerToken: String,
        @Body body: ClaimRewardRequest
    ): BackendActionResponse

    @POST("wallet/credit")
    suspend fun creditCoins(
        @Header("Authorization") bearerToken: String,
        @Body body: AdminWalletAdjustRequest
    ): BackendActionResponse

    @POST("wallet/debit")
    suspend fun debitCoins(
        @Header("Authorization") bearerToken: String,
        @Body body: AdminWalletAdjustRequest
    ): BackendActionResponse

    @POST("wallet/transfer-promo")
    suspend fun transferPromotionalCoins(
        @Header("Authorization") bearerToken: String,
        @Body body: PromoTransferRequest
    ): BackendActionResponse

    @POST("admin/reconcile-wallet")
    suspend fun reconcileWallet(
        @Header("Authorization") bearerToken: String,
        @Body body: ReconcileWalletRequest
    ): ReconcileWalletResponse

    // --- Phase 4 Business Ecosystem Endpoints ---
    @POST("business/host-applications/review")
    suspend fun reviewHostApplication(
        @Header("Authorization") bearerToken: String,
        @Body body: ReviewBusinessAppRequest
    ): BackendActionResponse

    @POST("business/agency-applications/review")
    suspend fun reviewAgencyApplication(
        @Header("Authorization") bearerToken: String,
        @Body body: ReviewBusinessAppRequest
    ): BackendActionResponse

    @POST("business/agencies/recruit")
    suspend fun recruitAgencyHost(
        @Header("Authorization") bearerToken: String,
        @Body body: AgencyRecruitRequest
    ): BackendActionResponse

    @POST("business/agencies/remove-member")
    suspend fun removeAgencyMember(
        @Header("Authorization") bearerToken: String,
        @Body body: AgencyRemoveMemberRequest
    ): BackendActionResponse

    @POST("business/agencies/managers/assign")
    suspend fun assignAgencyManager(
        @Header("Authorization") bearerToken: String,
        @Body body: AssignAgencyManagerRequest
    ): BackendActionResponse

    @POST("business/agencies/managers/revoke")
    suspend fun revokeAgencyManager(
        @Header("Authorization") bearerToken: String,
        @Body body: RevokeAgencyManagerRequest
    ): BackendActionResponse

    @POST("business/bd/register")
    suspend fun registerBusinessDeveloper(
        @Header("Authorization") bearerToken: String,
        @Body body: RegisterBdRequest
    ): BackendActionResponse

    @POST("business/agencies/assign-bd")
    suspend fun assignBdToAgency(
        @Header("Authorization") bearerToken: String,
        @Body body: AssignBdRequest
    ): BackendActionResponse

    @POST("business/agencies/suspend")
    suspend fun suspendAgency(
        @Header("Authorization") bearerToken: String,
        @Body body: SuspendAgencyRequest
    ): BackendActionResponse

    @POST("business/accounts/restore")
    suspend fun restoreBusinessAccount(
        @Header("Authorization") bearerToken: String,
        @Body body: RestoreAccountRequest
    ): BackendActionResponse

    @POST("business/announcements/send")
    suspend fun sendBusinessAnnouncement(
        @Header("Authorization") bearerToken: String,
        @Body body: SendBusinessAnnouncementRequest
    ): BackendActionResponse

    // --- Phase 5 Super Admin Control Endpoints ---
    @POST("admin/roles/assign")
    suspend fun assignRole(
        @Header("Authorization") bearerToken: String,
        @Body body: AssignRoleRequest
    ): BackendActionResponse

    @POST("admin/users/action")
    suspend fun performUserAction(
        @Header("Authorization") bearerToken: String,
        @Body body: AdminUserActionRequest
    ): BackendActionResponse

    @POST("admin/finance/reverse")
    suspend fun reverseTransaction(
        @Header("Authorization") bearerToken: String,
        @Body body: ReverseTransactionRequest
    ): BackendActionResponse

    @POST("admin/moderation/update-report")
    suspend fun updateModerationReport(
        @Header("Authorization") bearerToken: String,
        @Body body: UpdateReportRequest
    ): BackendActionResponse

    @POST("admin/agencies/transfer-owner")
    suspend fun transferAgencyOwner(
        @Header("Authorization") bearerToken: String,
        @Body body: TransferAgencyOwnerRequest
    ): BackendActionResponse

    @POST("admin/bd/status")
    suspend fun updateBdStatus(
        @Header("Authorization") bearerToken: String,
        @Body body: BdStatusRequest
    ): BackendActionResponse

    @POST("admin/bd/unassign")
    suspend fun unassignBd(
        @Header("Authorization") bearerToken: String,
        @Body body: UnassignBdRequest
    ): BackendActionResponse

    @POST("admin/hosts/reassign-agency")
    suspend fun reassignHostAgency(
        @Header("Authorization") bearerToken: String,
        @Body body: ReassignHostAgencyRequest
    ): BackendActionResponse

    @POST("admin/settings/update")
    suspend fun updatePlatformSettings(
        @Header("Authorization") bearerToken: String,
        @Body body: UpdatePlatformSettingsRequest
    ): BackendActionResponse

    @POST("admin/notifications/broadcast")
    suspend fun broadcastNotification(
        @Header("Authorization") bearerToken: String,
        @Body body: BroadcastNotificationRequest
    ): BackendActionResponse

    @POST("admin/exports/log")
    suspend fun logDataExport(
        @Header("Authorization") bearerToken: String,
        @Body body: LogExportRequest
    ): BackendActionResponse
}

object VeloraBackendClient {
    /**
     * Configured via VELORA_BACKEND_BASE_URL in the AI Studio Secrets panel (exposed via BuildConfig).
     * Intentionally empty when not deployed so no fake endpoints or secrets are committed.
     */
    val DEFAULT_BASE_URL: String
        get() = BuildConfig.VELORA_BACKEND_BASE_URL.trim()

    fun isConfigured(baseUrl: String = DEFAULT_BASE_URL): Boolean =
        baseUrl.startsWith("https://")

    fun create(baseUrl: String = DEFAULT_BASE_URL): VeloraBackendApi? {
        if (!isConfigured(baseUrl)) return null
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        val client = OkHttpClient.Builder()
            .addInterceptor(logging)
            .build()
        return Retrofit.Builder()
            .baseUrl(if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(VeloraBackendApi::class.java)
    }
}
