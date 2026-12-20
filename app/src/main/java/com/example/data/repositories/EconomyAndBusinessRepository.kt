package com.example.data.repositories

import android.content.Context
import com.example.R
import com.example.core.network.AdminWalletAdjustRequest
import com.example.core.network.ClaimRewardRequest
import com.example.core.network.OperationType
import com.example.core.network.PromoTransferRequest
import com.example.core.network.ReconcileWalletRequest
import com.example.core.network.RedeemVipRequest
import com.example.core.network.VeloraBackendClient
import com.example.core.network.VerifyPurchaseRequest
import com.example.core.network.handleFirestoreError
import com.example.data.models.AchievementRecord
import com.example.data.models.AdminAuditLog
import com.example.data.models.Agency
import com.example.data.models.AgencyApplication
import com.example.data.models.CoinPackage
import com.example.data.models.DailyTask
import com.example.data.models.GiftCatalogItem
import com.example.data.models.GiftTransaction
import com.example.data.models.HostApplication
import com.example.data.models.LeaderboardEntry
import com.example.data.models.LevelConfig
import com.example.data.models.ModerationReport
import com.example.data.models.PromoCampaign
import com.example.data.models.PurchaseRecord
import com.example.data.models.SuspiciousActivityFlag
import com.example.data.models.VipHistoryEntry
import com.example.data.models.VipMembership
import com.example.data.models.VipPackage
import com.example.data.models.Wallet
import com.example.data.models.WalletTransaction
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class EconomyAndBusinessRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    // --- READ-ONLY WALLET & ECONOMY CATALOG ---
    fun observeWallet(userId: String): Flow<Wallet?> =
        db.collection("wallets").document(userId)
            .snapshots()
            .map { it.toObject(Wallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeTransactions(userId: String): Flow<List<WalletTransaction>> =
        db.collection("walletTransactions")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observeGifts(): Flow<List<GiftCatalogItem>> =
        db.collection("gifts")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(GiftCatalogItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy<GiftCatalogItem> { it.sortOrder }.thenBy { it.coinPrice })
            }

    fun observeAllGiftsForAdmin(): Flow<List<GiftCatalogItem>> =
        db.collection("gifts")
            .snapshots()
            .map { snap ->
                snap.toObjects(GiftCatalogItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy<GiftCatalogItem> { it.sortOrder }.thenBy { it.coinPrice })
            }

    fun observeGiftTransactionsSent(userId: String): Flow<List<GiftTransaction>> =
        db.collection("giftTransactions")
            .whereEqualTo("senderId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(GiftTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observeGiftTransactionsReceived(userId: String): Flow<List<GiftTransaction>> =
        db.collection("giftTransactions")
            .whereEqualTo("receiverId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(GiftTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observeCoinPackages(): Flow<List<CoinPackage>> =
        db.collection("coinPackages")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(CoinPackage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy<CoinPackage> { it.sortOrder }.thenBy { it.coins })
            }

    fun observeAllCoinPackagesForAdmin(): Flow<List<CoinPackage>> =
        db.collection("coinPackages")
            .snapshots()
            .map { snap ->
                snap.toObjects(CoinPackage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy<CoinPackage> { it.sortOrder }.thenBy { it.coins })
            }

    fun observeVipPackages(): Flow<List<VipPackage>> =
        db.collection("vipPackages")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(VipPackage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy<VipPackage> { it.sortOrder }.thenBy { it.coinPrice })
            }

    fun observeAllVipPackagesForAdmin(): Flow<List<VipPackage>> =
        db.collection("vipPackages")
            .snapshots()
            .map { snap ->
                snap.toObjects(VipPackage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy<VipPackage> { it.sortOrder }.thenBy { it.coinPrice })
            }

    fun observeVipMembership(userId: String): Flow<VipMembership?> =
        db.collection("vipMemberships").document(userId)
            .snapshots()
            .map { it.toObject(VipMembership::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeVipHistory(userId: String): Flow<List<VipHistoryEntry>> =
        db.collection("vipHistory")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(VipHistoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observeLevelConfigs(): Flow<List<LevelConfig>> =
        db.collection("levelConfigs")
            .snapshots()
            .map { snap ->
                snap.toObjects(LevelConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.level }
            }

    fun observeAchievements(userId: String): Flow<List<AchievementRecord>> =
        db.collection("userAchievements")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(AchievementRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.unlockedAt?.toDate()?.time ?: 0L }
            }

    fun observeMyPurchases(userId: String): Flow<List<PurchaseRecord>> =
        db.collection("purchaseRecords")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(PurchaseRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observeAllPurchasesForAdmin(): Flow<List<PurchaseRecord>> =
        db.collection("purchaseRecords")
            .snapshots()
            .map { snap ->
                snap.toObjects(PurchaseRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observeAllTransactionsForAdmin(): Flow<List<WalletTransaction>> =
        db.collection("walletTransactions")
            .snapshots()
            .map { snap ->
                snap.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observePromoCampaigns(adminAll: Boolean = false): Flow<List<PromoCampaign>> =
        (if (adminAll) db.collection("promoCampaigns") else db.collection("promoCampaigns").whereEqualTo("active", true))
            .snapshots()
            .map { snap ->
                snap.toObjects(PromoCampaign::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observeSuspiciousActivities(): Flow<List<SuspiciousActivityFlag>> =
        db.collection("suspiciousActivities")
            .snapshots()
            .map { snap ->
                snap.toObjects(SuspiciousActivityFlag::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observeDailyTasks(): Flow<List<DailyTask>> =
        db.collection("dailyTasks")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(DailyTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeLeaderboard(period: String): Flow<List<LeaderboardEntry>> =
        db.collection("leaderboards")
            .whereEqualTo("period", period)
            .snapshots()
            .map { snap ->
                snap.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.score }
                    .mapIndexed { index, entry -> entry.copy(rank = (index + 1).toLong()) }
            }

    // --- SERVER-VERIFIED ECONOMY ACTIONS ---
    private suspend fun requireBearer(): Pair<com.example.core.network.VeloraBackendApi, String> {
        val api = VeloraBackendClient.create()
            ?: throw IllegalStateException("Backend API not configured (set VELORA_BACKEND_BASE_URL in Secrets).")
        val token = auth.currentUser?.getIdToken(false)?.await()?.token
            ?: throw IllegalStateException("Please sign in with Google again.")
        return api to "Bearer $token"
    }

    suspend fun verifyPlayPurchaseOnBackend(
        productId: String,
        purchaseToken: String,
        orderId: String,
        isSubscription: Boolean
    ): Result<String> = try {
        val (api, bearer) = requireBearer()
        val body = VerifyPurchaseRequest(productId, purchaseToken, orderId)
        val res = if (isSubscription) {
            api.verifyVipSubscription(bearer, body)
        } else {
            api.verifyCoinPurchase(bearer, body)
        }
        if (res.success) Result.success(res.message) else Result.failure(IllegalStateException(res.message))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun redeemVipWithCoins(packageId: String): Result<String> = try {
        val (api, bearer) = requireBearer()
        val res = api.redeemVipWithCoins(bearer, RedeemVipRequest(packageId, UUID.randomUUID().toString()))
        if (res.success) Result.success(res.message) else Result.failure(IllegalStateException(res.message))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun claimDailyTask(taskId: String): Result<String> = try {
        val (api, bearer) = requireBearer()
        val res = api.claimDailyReward(bearer, ClaimRewardRequest(taskId, UUID.randomUUID().toString()))
        if (res.success) Result.success(res.message) else Result.failure(IllegalStateException(res.message))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun adminAdjustWallet(
        targetUserId: String,
        amount: Long,
        reason: String,
        isCredit: Boolean
    ): Result<String> = try {
        val (api, bearer) = requireBearer()
        val req = AdminWalletAdjustRequest(targetUserId.trim(), amount, reason.trim(), UUID.randomUUID().toString())
        val res = if (isCredit) api.creditCoins(bearer, req) else api.debitCoins(bearer, req)
        if (res.success) Result.success(res.message) else Result.failure(IllegalStateException(res.message))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun adminTransferPromoCoins(
        targetUserId: String,
        campaignId: String,
        amount: Long,
        reason: String
    ): Result<String> = try {
        val (api, bearer) = requireBearer()
        val res = api.transferPromotionalCoins(bearer, PromoTransferRequest(targetUserId.trim(), campaignId.trim(), amount, reason.trim()))
        if (res.success) Result.success(res.message) else Result.failure(IllegalStateException(res.message))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun adminReconcileWallet(targetUserId: String): Result<String> = try {
        val (api, bearer) = requireBearer()
        val res = api.reconcileWallet(bearer, ReconcileWalletRequest(targetUserId.trim()))
        Result.success("${res.message} (Stored: ${res.storedBalance}, Ledger: ${res.computedBalance})")
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // --- HOST APPLICATIONS ---
    fun observeMyHostApplications(userId: String): Flow<List<HostApplication>> =
        db.collection("hostApplications")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(HostApplication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    suspend fun submitHostApplication(
        displayName: String,
        experience: String,
        preferredCategory: String,
        sampleSchedule: String,
        agencyId: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            require(experience.trim().length in 5..500) { "Please describe your hosting experience (5-500 chars)." }
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("displayName", displayName.ifBlank { "Host Applicant" }.take(60))
                put("experience", experience.trim())
                put("preferredCategory", preferredCategory.ifBlank { "Music" }.take(40))
                if (sampleSchedule.isNotBlank()) put("sampleSchedule", sampleSchedule.trim().take(160))
                if (agencyId.isNotBlank()) put("agencyId", agencyId.trim().take(128))
                put("status", "PENDING")
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("hostApplications").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "hostApplications")
            Result.failure(e)
        }
    }

    // --- AGENCIES ---
    fun observeActiveAgencies(): Flow<List<Agency>> =
        db.collection("agencies")
            .whereEqualTo("status", "ACTIVE")
            .snapshots()
            .map { snap ->
                snap.toObjects(Agency::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeOwnedAgencies(ownerId: String): Flow<List<Agency>> =
        db.collection("agencies")
            .whereEqualTo("ownerId", ownerId)
            .snapshots()
            .map { snap ->
                snap.toObjects(Agency::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeBdAgencies(bdId: String): Flow<List<Agency>> =
        db.collection("agencies")
            .whereEqualTo("bdId", bdId)
            .snapshots()
            .map { snap ->
                snap.toObjects(Agency::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeMyAgencyApplications(ownerId: String): Flow<List<AgencyApplication>> =
        db.collection("agencyApplications")
            .whereEqualTo("ownerId", ownerId)
            .snapshots()
            .map { snap ->
                snap.toObjects(AgencyApplication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    suspend fun submitAgencyApplication(
        agencyName: String,
        description: String,
        region: String,
        contactNote: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            require(agencyName.trim().length in 2..60) { "Agency name must be 2-60 characters." }
            require(description.trim().length in 5..400) { "Description must be 5-400 characters." }
            val payload = buildMap<String, Any> {
                put("ownerId", uid)
                put("agencyName", agencyName.trim())
                put("description", description.trim())
                put("region", region.ifBlank { "Global" }.take(60))
                if (contactNote.isNotBlank()) put("contactNote", contactNote.trim().take(200))
                put("status", "PENDING")
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("agencyApplications").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "agencyApplications")
            Result.failure(e)
        }
    }

    // --- ADMIN CONSOLE OPERATIONS (Protected by Firestore isAdmin() rules) ---
    fun observeAllHostApplications(): Flow<List<HostApplication>> =
        db.collection("hostApplications")
            .snapshots()
            .map { snap ->
                snap.toObjects(HostApplication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeAllAgencyApplications(): Flow<List<AgencyApplication>> =
        db.collection("agencyApplications")
            .snapshots()
            .map { snap ->
                snap.toObjects(AgencyApplication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeAllReports(): Flow<List<ModerationReport>> =
        db.collection("reports")
            .snapshots()
            .map { snap ->
                snap.toObjects(ModerationReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeAuditLogs(): Flow<List<AdminAuditLog>> =
        db.collection("adminAuditLogs")
            .snapshots()
            .map { snap ->
                snap.toObjects(AdminAuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    suspend fun reviewHostApplication(
        app: HostApplication,
        approve: Boolean,
        rejectionReason: String = ""
    ): Result<Unit> {
        val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val status = if (approve) "APPROVED" else "REJECTED"
            db.collection("hostApplications").document(app.id).update(
                buildMap<String, Any> {
                    put("status", status)
                    if (!approve && rejectionReason.isNotBlank()) put("rejectionReason", rejectionReason.take(240))
                    put("updatedAt", FieldValue.serverTimestamp())
                }
            ).await()
            if (approve) {
                db.collection("userProfiles").document(app.userId).update(
                    mapOf(
                        "role" to "HOST",
                        "hostApproved" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            writeAuditLog(adminUid, "HOST_$status", "USER", app.userId, "${app.displayName} host application $status")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "hostApplications/${app.id}")
            Result.failure(e)
        }
    }

    suspend fun reviewAgencyApplication(app: AgencyApplication, approve: Boolean): Result<Unit> {
        val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val status = if (approve) "APPROVED" else "REJECTED"
            db.collection("agencyApplications").document(app.id).update(
                mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            if (approve) {
                db.collection("agencies").document().set(
                    mapOf(
                        "ownerId" to app.ownerId,
                        "name" to app.agencyName,
                        "description" to app.description,
                        "region" to app.region,
                        "status" to "ACTIVE",
                        "memberCount" to 1L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            writeAuditLog(adminUid, "AGENCY_$status", "AGENCY", app.id, "${app.agencyName} $status")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "agencyApplications/${app.id}")
            Result.failure(e)
        }
    }

    suspend fun resolveReport(reportId: String, newStatus: String): Result<Unit> {
        val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            db.collection("reports").document(reportId).update(mapOf("status" to newStatus)).await()
            writeAuditLog(adminUid, "REPORT_$newStatus", "REPORT", reportId, "Report marked $newStatus")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "reports/$reportId")
            Result.failure(e)
        }
    }

    suspend fun adminCloseRoom(roomId: String, roomTitle: String): Result<Unit> {
        val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            db.collection("liveRooms").document(roomId).update(
                mapOf("status" to "CLOSED", "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            writeAuditLog(adminUid, "CLOSE_ROOM", "ROOM", roomId, "Closed room: ${roomTitle.take(100)}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "liveRooms/$roomId")
            Result.failure(e)
        }
    }

    // --- ADMIN ECONOMY CATALOG CRUD (Protected by isAdmin() / isSuperAdmin() Firestore rules) ---
    suspend fun saveCoinPackage(pkg: CoinPackage): Result<Unit> {
        val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val docRef = if (pkg.id.isNotBlank()) db.collection("coinPackages").document(pkg.id) else db.collection("coinPackages").document()
            val payload = mapOf(
                "name" to pkg.name.trim().take(60),
                "coins" to pkg.coins.coerceAtLeast(1L),
                "bonusCoins" to pkg.bonusCoins.coerceAtLeast(0L),
                "priceLabel" to pkg.priceLabel.trim().take(32),
                "priceAmountMicros" to pkg.priceAmountMicros.coerceAtLeast(0L),
                "currency" to pkg.currency.ifBlank { "USD" }.take(8),
                "playProductId" to pkg.playProductId.trim().take(100),
                "badge" to pkg.badge.trim().take(24),
                "sortOrder" to pkg.sortOrder,
                "promotional" to pkg.promotional,
                "active" to pkg.active
            )
            docRef.set(payload).await()
            writeAuditLog(adminUid, "UPSERT_COIN_PKG", "COIN_PACKAGE", docRef.id, "Saved ${pkg.name} (${pkg.coins} coins)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleCoinPackageActive(packageId: String, active: Boolean): Result<Unit> = try {
        val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        db.collection("coinPackages").document(packageId).update("active", active).await()
        writeAuditLog(adminUid, if (active) "ACTIVATE_COIN_PKG" else "DEACTIVATE_COIN_PKG", "COIN_PACKAGE", packageId, "Set active=$active")
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun saveGift(gift: GiftCatalogItem): Result<Unit> {
        val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val docRef = if (gift.id.isNotBlank()) db.collection("gifts").document(gift.id) else db.collection("gifts").document()
            val payload = mapOf(
                "name" to gift.name.trim().take(50),
                "description" to gift.description.trim().take(200),
                "category" to gift.category.ifBlank { "Basic" }.take(32),
                "coinPrice" to gift.coinPrice.coerceAtLeast(1L),
                "imageUrl" to gift.imageUrl.trim().take(500),
                "animationType" to gift.animationType.ifBlank { "FLOAT" }.take(24),
                "animationTier" to gift.animationTier.ifBlank { "BASIC" }.take(16),
                "soundEffectKey" to gift.soundEffectKey.ifBlank { "chime_soft" }.take(32),
                "sortOrder" to gift.sortOrder,
                "active" to gift.active
            )
            docRef.set(payload).await()
            writeAuditLog(adminUid, "UPSERT_GIFT", "GIFT", docRef.id, "Saved ${gift.name} (${gift.coinPrice} coins)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleGiftActive(giftId: String, active: Boolean): Result<Unit> = try {
        val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        db.collection("gifts").document(giftId).update("active", active).await()
        writeAuditLog(adminUid, if (active) "ACTIVATE_GIFT" else "DEACTIVATE_GIFT", "GIFT", giftId, "Set active=$active")
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteGift(giftId: String): Result<Unit> = try {
        val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        db.collection("gifts").document(giftId).delete().await()
        writeAuditLog(adminUid, "DELETE_GIFT", "GIFT", giftId, "Removed gift $giftId")
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun saveVipPackage(pkg: VipPackage): Result<Unit> {
        val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val docRef = if (pkg.id.isNotBlank()) db.collection("vipPackages").document(pkg.id) else db.collection("vipPackages").document()
            val payload = mapOf(
                "tier" to pkg.tier.ifBlank { "SILVER" }.take(20),
                "title" to pkg.title.trim().take(60),
                "durationDays" to pkg.durationDays.coerceAtLeast(1L),
                "coinPrice" to pkg.coinPrice.coerceAtLeast(0L),
                "playProductId" to pkg.playProductId.trim().take(100),
                "perks" to pkg.perks.trim().take(240),
                "frameKey" to pkg.frameKey.ifBlank { "silver_halo" }.take(40),
                "entryEffectKey" to pkg.entryEffectKey.ifBlank { "glint" }.take(40),
                "themeKey" to pkg.themeKey.ifBlank { "obsidian" }.take(40),
                "badgeColorHex" to pkg.badgeColorHex.ifBlank { "#D6B26E" }.take(16),
                "exclusiveGiftsOnly" to pkg.exclusiveGiftsOnly,
                "sortOrder" to pkg.sortOrder,
                "active" to pkg.active
            )
            docRef.set(payload).await()
            writeAuditLog(adminUid, "UPSERT_VIP_PKG", "VIP_PACKAGE", docRef.id, "Saved ${pkg.title}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun savePromoCampaign(campaign: PromoCampaign): Result<Unit> {
        val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val docRef = if (campaign.id.isNotBlank()) db.collection("promoCampaigns").document(campaign.id) else db.collection("promoCampaigns").document()
            docRef.set(
                mapOf(
                    "title" to campaign.title.trim().take(80),
                    "description" to campaign.description.trim().take(240),
                    "bonusCoins" to campaign.bonusCoins.coerceAtLeast(1L),
                    "maxClaims" to campaign.maxClaims.coerceAtLeast(1L),
                    "claimedCount" to campaign.claimedCount,
                    "active" to campaign.active,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(adminUid, "UPSERT_PROMO", "PROMO", docRef.id, "Saved promo ${campaign.title}")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resolveSuspiciousFlag(flagId: String, status: String): Result<Unit> = try {
        val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        db.collection("suspiciousActivities").document(flagId).update("status", status).await()
        writeAuditLog(adminUid, "FLAG_$status", "SECURITY", flagId, "Marked flag $status")
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    private suspend fun writeAuditLog(
        adminUid: String,
        action: String,
        targetType: String,
        targetId: String,
        summary: String
    ) {
        try {
            db.collection("adminAuditLogs").document().set(
                mapOf(
                    "adminId" to adminUid,
                    "action" to action.take(80),
                    "targetType" to targetType.take(40),
                    "targetId" to targetId.take(128),
                    "summary" to summary.take(300),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
            // Audit log failures should not crash the main admin action toast
        }
    }
}
