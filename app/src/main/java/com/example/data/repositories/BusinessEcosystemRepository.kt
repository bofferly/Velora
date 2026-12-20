package com.example.data.repositories

import android.content.Context
import com.example.R
import com.example.core.common.BusinessMath
import com.example.core.network.AgencyRecruitRequest
import com.example.core.network.AgencyRemoveMemberRequest
import com.example.core.network.AssignAgencyManagerRequest
import com.example.core.network.AssignBdRequest
import com.example.core.network.OperationType
import com.example.core.network.RegisterBdRequest
import com.example.core.network.RestoreAccountRequest
import com.example.core.network.ReviewBusinessAppRequest
import com.example.core.network.RevokeAgencyManagerRequest
import com.example.core.network.SendBusinessAnnouncementRequest
import com.example.core.network.SuspendAgencyRequest
import com.example.core.network.VeloraBackendApi
import com.example.core.network.VeloraBackendClient
import com.example.core.network.handleFirestoreError
import com.example.data.models.Agency
import com.example.data.models.AgencyApplication
import com.example.data.models.AgencyManager
import com.example.data.models.AgencyMember
import com.example.data.models.AgencyPerformance
import com.example.data.models.BDAgencyAssignment
import com.example.data.models.BusinessAnnouncement
import com.example.data.models.BusinessAuditLog
import com.example.data.models.BusinessDeveloper
import com.example.data.models.HostApplication
import com.example.data.models.HostPerformance
import com.example.data.models.HostProfile
import com.example.data.models.RecruitmentRecord
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Phase 4 repository for Host Profiles, Agencies, Managers, Business Developers,
 * Recruitment Records, real Performance Metrics, Business Announcements, and Audit Logs.
 * All privileged mutations route strictly through [VeloraBackendApi] (Cloud Functions).
 */
class BusinessEcosystemRepository(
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
            ?: throw IllegalStateException("Business backend API not configured (set VELORA_BACKEND_BASE_URL in Secrets).")
        val token = auth.currentUser?.getIdToken(false)?.await()?.token
            ?: throw IllegalStateException("Please sign in with Google again.")
        return api to "Bearer $token"
    }

    // --- HOST ---
    fun observeHostProfile(userId: String): Flow<HostProfile?> =
        db.collection("hostProfiles").document(userId)
            .snapshots()
            .map { it.toObject(HostProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeHostPerformance(hostId: String): Flow<List<HostPerformance>> =
        db.collection("hostPerformance")
            .whereEqualTo("hostId", hostId)
            .snapshots()
            .map { snap ->
                snap.toObjects(HostPerformance::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.periodKey }
            }

    suspend fun submitHostApplicationFull(
        existingApps: List<HostApplication>,
        displayName: String,
        username: String,
        country: String,
        language: String,
        ageEligible: Boolean,
        experience: String,
        introduction: String,
        avatarUrl: String,
        preferredCategory: String,
        sampleSchedule: String,
        agencyId: String,
        agencyName: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            require(ageEligible) { "You must confirm 18+ age eligibility to apply as a host." }
            require(!BusinessMath.hasDuplicatePendingHostApplication(existingApps, uid)) {
                "You already have a pending or under-review host application."
            }
            require(displayName.trim().length in 2..60) { "Full name must be 2–60 characters." }
            require(experience.trim().length in 5..500) { "Hosting experience must be 5–500 characters." }

            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("displayName", displayName.trim().take(60))
                put("username", username.trim().take(40))
                put("country", country.ifBlank { "Global" }.take(60))
                put("language", language.ifBlank { "English" }.take(40))
                put("ageEligible", true)
                put("experience", experience.trim().take(500))
                if (introduction.isNotBlank()) put("introduction", introduction.trim().take(400))
                if (avatarUrl.isNotBlank()) put("avatarUrl", avatarUrl.trim().take(500))
                put("preferredCategory", preferredCategory.ifBlank { "Music" }.take(40))
                if (sampleSchedule.isNotBlank()) put("sampleSchedule", sampleSchedule.trim().take(160))
                if (agencyId.isNotBlank()) put("agencyId", agencyId.trim().take(128))
                if (agencyName.isNotBlank()) put("agencyName", agencyName.trim().take(60))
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

    // --- AGENCIES & MANAGERS ---
    fun observeAllAgencies(): Flow<List<Agency>> =
        db.collection("agencies")
            .snapshots()
            .map { snap ->
                snap.toObjects(Agency::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.memberCount }
            }

    fun observeAgencyMembers(agencyId: String): Flow<List<AgencyMember>> {
        if (agencyId.isBlank()) return flowOf(emptyList())
        return db.collection("agencyMembers")
            .whereEqualTo("agencyId", agencyId)
            .snapshots()
            .map { snap ->
                snap.toObjects(AgencyMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.joinedAt?.toDate()?.time ?: 0L }
            }
    }

    fun observeAgencyManagers(agencyId: String): Flow<List<AgencyManager>> {
        if (agencyId.isBlank()) return flowOf(emptyList())
        return db.collection("agencyManagers")
            .whereEqualTo("agencyId", agencyId)
            .snapshots()
            .map { snap ->
                snap.toObjects(AgencyManager::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.assignedAt?.toDate()?.time ?: 0L }
            }
    }

    fun observeMyManagerRoles(userId: String): Flow<List<AgencyManager>> =
        db.collection("agencyManagers")
            .whereEqualTo("userId", userId)
            .whereEqualTo("status", "ACTIVE")
            .snapshots()
            .map { snap ->
                snap.toObjects(AgencyManager::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeHostApplicationsForAgency(agencyId: String): Flow<List<HostApplication>> {
        if (agencyId.isBlank()) return flowOf(emptyList())
        return db.collection("hostApplications")
            .whereEqualTo("agencyId", agencyId)
            .snapshots()
            .map { snap ->
                snap.toObjects(HostApplication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
    }

    fun observeAgencyPerformance(agencyId: String): Flow<List<AgencyPerformance>> {
        if (agencyId.isBlank()) return flowOf(emptyList())
        return db.collection("agencyPerformance")
            .whereEqualTo("agencyId", agencyId)
            .snapshots()
            .map { snap ->
                snap.toObjects(AgencyPerformance::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.periodKey }
            }
    }

    fun observeRecruitmentRecords(agencyId: String): Flow<List<RecruitmentRecord>> {
        if (agencyId.isBlank()) return flowOf(emptyList())
        return db.collection("recruitmentRecords")
            .whereEqualTo("agencyId", agencyId)
            .snapshots()
            .map { snap ->
                snap.toObjects(RecruitmentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
    }

    suspend fun submitAgencyApplicationFull(
        existingApps: List<AgencyApplication>,
        agencyName: String,
        ownerName: String,
        description: String,
        logoUrl: String,
        region: String,
        country: String,
        contactDetails: String,
        businessInfo: String,
        declarationAccepted: Boolean,
        recommendedByBdId: String = ""
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            require(declarationAccepted) { "Please accept the agency partnership declaration." }
            if (recommendedByBdId.isBlank()) {
                require(!BusinessMath.hasDuplicatePendingAgencyApplication(existingApps, uid)) {
                    "You already have a pending or under-review agency registration."
                }
            }
            require(agencyName.trim().length in 2..60) { "Agency name must be 2–60 characters." }
            require(description.trim().length in 5..400) { "Description must be 5–400 characters." }
            val agencyCode = BusinessMath.generateBusinessCode("AG", "${uid}_${agencyName.trim()}")
            val payload = buildMap<String, Any> {
                put("agencyCode", agencyCode)
                put("ownerId", uid)
                put("ownerName", ownerName.ifBlank { "Agency Owner" }.take(60))
                put("agencyName", agencyName.trim())
                put("description", description.trim())
                if (logoUrl.isNotBlank()) put("logoUrl", logoUrl.trim().take(500))
                put("region", region.ifBlank { "Global" }.take(60))
                put("country", country.ifBlank { "Global" }.take(60))
                if (contactDetails.isNotBlank()) {
                    put("contactDetails", contactDetails.trim().take(200))
                    put("contactNote", contactDetails.trim().take(200))
                }
                if (businessInfo.isNotBlank()) put("businessInfo", businessInfo.trim().take(300))
                put("declarationAccepted", true)
                if (recommendedByBdId.isNotBlank()) put("recommendedByBdId", recommendedByBdId.trim().take(128))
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

    suspend fun updateAgencyProfile(
        agencyId: String,
        description: String,
        logoUrl: String,
        contactDetails: String
    ): Result<Unit> = try {
        db.collection("agencies").document(agencyId).update(
            mapOf(
                "description" to description.trim().take(400),
                "logoUrl" to logoUrl.trim().take(500),
                "contactDetails" to contactDetails.trim().take(200),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "agencies/$agencyId")
        Result.failure(e)
    }

    // --- BUSINESS DEVELOPER ---
    fun observeBdProfile(userId: String): Flow<BusinessDeveloper?> =
        db.collection("businessDevelopers").document(userId)
            .snapshots()
            .map { it.toObject(BusinessDeveloper::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeAllBds(): Flow<List<BusinessDeveloper>> =
        db.collection("businessDevelopers")
            .snapshots()
            .map { snap ->
                snap.toObjects(BusinessDeveloper::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.assignedAgenciesCount }
            }

    fun observeBdAssignments(bdId: String): Flow<List<BDAgencyAssignment>> =
        db.collection("bdAgencyAssignments")
            .whereEqualTo("bdId", bdId)
            .snapshots()
            .map { snap ->
                snap.toObjects(BDAgencyAssignment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.status == "ACTIVE" }
            }

    fun observeAllBdAssignments(): Flow<List<BDAgencyAssignment>> =
        db.collection("bdAgencyAssignments")
            .snapshots()
            .map { snap ->
                snap.toObjects(BDAgencyAssignment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeRecommendedAgencyAppsByBd(bdId: String): Flow<List<AgencyApplication>> =
        db.collection("agencyApplications")
            .whereEqualTo("recommendedByBdId", bdId)
            .snapshots()
            .map { snap ->
                snap.toObjects(AgencyApplication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    // --- ANNOUNCEMENTS & AUDIT ---
    fun observeBusinessAnnouncements(): Flow<List<BusinessAnnouncement>> =
        db.collection("businessAnnouncements")
            .snapshots()
            .map { snap ->
                snap.toObjects(BusinessAnnouncement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observeBusinessAuditLogs(): Flow<List<BusinessAuditLog>> =
        db.collection("businessAuditLogs")
            .snapshots()
            .map { snap ->
                snap.toObjects(BusinessAuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    // --- SERVER-VERIFIED CLOUD FUNCTION ACTIONS ---
    suspend fun reviewHostAppViaBackend(
        applicationId: String,
        decision: String,
        rejectionReason: String = ""
    ): Result<String> = try {
        val (api, bearer) = requireBearer()
        val res = api.reviewHostApplication(bearer, ReviewBusinessAppRequest(applicationId, decision, rejectionReason))
        if (res.success) Result.success(res.message) else Result.failure(IllegalStateException(res.message))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun reviewAgencyAppViaBackend(
        applicationId: String,
        decision: String,
        rejectionReason: String = ""
    ): Result<String> = try {
        val (api, bearer) = requireBearer()
        val res = api.reviewAgencyApplication(bearer, ReviewBusinessAppRequest(applicationId, decision, rejectionReason))
        if (res.success) Result.success(res.message) else Result.failure(IllegalStateException(res.message))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun recruitHost(agencyId: String, targetUserId: String, note: String = ""): Result<String> = try {
        val (api, bearer) = requireBearer()
        val res = api.recruitAgencyHost(bearer, AgencyRecruitRequest(agencyId, targetUserId.trim(), note.trim()))
        if (res.success) Result.success(res.message) else Result.failure(IllegalStateException(res.message))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun removeMember(agencyId: String, targetUserId: String, reason: String = ""): Result<String> = try {
        val (api, bearer) = requireBearer()
        val res = api.removeAgencyMember(bearer, AgencyRemoveMemberRequest(agencyId, targetUserId.trim(), reason.trim()))
        if (res.success) Result.success(res.message) else Result.failure(IllegalStateException(res.message))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun assignManager(
        agencyId: String,
        targetUserId: String,
        permissions: List<String> = BusinessMath.MANAGER_DEFAULT_PERMISSIONS
    ): Result<String> = try {
        val (api, bearer) = requireBearer()
        val safePerms = BusinessMath.filterSafeManagerPermissions(permissions)
        val res = api.assignAgencyManager(bearer, AssignAgencyManagerRequest(agencyId, targetUserId.trim(), safePerms))
        if (res.success) Result.success(res.message) else Result.failure(IllegalStateException(res.message))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun revokeManager(agencyId: String, targetUserId: String): Result<String> = try {
        val (api, bearer) = requireBearer()
        val res = api.revokeAgencyManager(bearer, RevokeAgencyManagerRequest(agencyId, targetUserId.trim()))
        if (res.success) Result.success(res.message) else Result.failure(IllegalStateException(res.message))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun registerBd(targetUserId: String, country: String, contactInfo: String): Result<String> = try {
        val (api, bearer) = requireBearer()
        val res = api.registerBusinessDeveloper(bearer, RegisterBdRequest(targetUserId.trim(), country.trim(), contactInfo.trim()))
        if (res.success) Result.success(res.message) else Result.failure(IllegalStateException(res.message))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun assignBdToAgency(agencyId: String, bdUserId: String): Result<String> = try {
        val (api, bearer) = requireBearer()
        val res = api.assignBdToAgency(bearer, AssignBdRequest(agencyId.trim(), bdUserId.trim()))
        if (res.success) Result.success(res.message) else Result.failure(IllegalStateException(res.message))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun setAgencySuspended(agencyId: String, suspend: Boolean, reason: String): Result<String> = try {
        val (api, bearer) = requireBearer()
        val res = api.suspendAgency(bearer, SuspendAgencyRequest(agencyId.trim(), suspend, reason.trim()))
        if (res.success) Result.success(res.message) else Result.failure(IllegalStateException(res.message))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun restoreAccount(targetUserId: String, agencyId: String = ""): Result<String> = try {
        val (api, bearer) = requireBearer()
        val res = api.restoreBusinessAccount(bearer, RestoreAccountRequest(targetUserId.trim(), agencyId.trim()))
        if (res.success) Result.success(res.message) else Result.failure(IllegalStateException(res.message))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun sendAnnouncement(
        audienceType: String,
        targetAgencyId: String,
        title: String,
        body: String
    ): Result<String> = try {
        val (api, bearer) = requireBearer()
        val res = api.sendBusinessAnnouncement(
            bearer,
            SendBusinessAnnouncementRequest(audienceType, targetAgencyId.trim(), title.trim(), body.trim())
        )
        if (res.success) Result.success(res.message) else Result.failure(IllegalStateException(res.message))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
