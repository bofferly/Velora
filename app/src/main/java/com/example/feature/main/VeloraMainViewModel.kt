package com.example.feature.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.common.AdminLogic
import com.example.core.common.EconomyMath
import com.example.core.common.EconomyStats
import com.example.core.common.UiState
import com.example.core.common.UserRole
import com.example.core.network.unwrapFirestoreError
import com.example.data.models.AchievementRecord
import com.example.data.models.AdminAuditLog
import com.example.data.models.AdminNotificationLog
import com.example.data.models.AdminRegistryEntry
import com.example.data.models.Agency
import com.example.data.models.DataExportRecord
import com.example.data.models.ExtendedReport
import com.example.data.models.PlatformSettings
import com.example.data.models.StructuredAuditLog
import com.example.data.models.AgencyApplication
import com.example.data.models.AgencyManager
import com.example.data.models.AgencyMember
import com.example.data.models.AgencyPerformance
import com.example.data.models.BDAgencyAssignment
import com.example.data.models.BlockedUser
import com.example.data.models.BusinessAnnouncement
import com.example.data.models.BusinessAuditLog
import com.example.data.models.BusinessDeveloper
import com.example.data.models.CoinPackage
import com.example.data.models.Conversation
import com.example.data.models.DailyTask
import com.example.data.models.FriendRequest
import com.example.data.models.GiftCatalogItem
import com.example.data.models.GiftTransaction
import com.example.data.models.HostApplication
import com.example.data.models.HostPerformance
import com.example.data.models.HostProfile
import com.example.data.models.LeaderboardEntry
import com.example.data.models.LevelConfig
import com.example.data.models.LiveRoom
import com.example.data.models.ModerationReport
import com.example.data.models.NotificationItem
import com.example.data.models.PromoCampaign
import com.example.data.models.PurchaseRecord
import com.example.data.models.RecruitmentRecord
import com.example.data.models.SuspiciousActivityFlag
import com.example.data.models.UserProfile
import com.example.data.models.VipHistoryEntry
import com.example.data.models.VipMembership
import com.example.data.models.VipPackage
import com.example.data.models.Wallet
import com.example.data.models.WalletTransaction
import com.example.data.repositories.BusinessEcosystemRepository
import com.example.data.repositories.EconomyAndBusinessRepository
import com.example.data.repositories.LiveRoomRepository
import com.example.data.repositories.MessagingRepository
import com.example.data.repositories.SuperAdminRepository
import com.example.data.repositories.UserRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.util.Calendar
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class VeloraMainViewModel(
    val userRepository: UserRepository,
    val liveRoomRepository: LiveRoomRepository,
    val messagingRepository: MessagingRepository,
    val economyRepository: EconomyAndBusinessRepository,
    val businessRepository: BusinessEcosystemRepository,
    val superAdminRepository: SuperAdminRepository,
    val currentUserId: String
) : ViewModel() {

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    val isBootstrapAdmin: Boolean
        get() {
            val u = Firebase.auth.currentUser ?: return false
            return u.email.equals("bofferlyofficial@gmail.com", ignoreCase = true) && u.isEmailVerified
        }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    val currentProfile: StateFlow<UiState<UserProfile?>> = userRepository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { err ->
            val root = unwrapFirestoreError(err)
            emit(UiState.Error(root.message ?: "Unable to load profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val visibleProfiles: StateFlow<UiState<List<UserProfile>>> = userRepository.observeVisibleProfiles(currentUserId)
        .map<List<UserProfile>, UiState<List<UserProfile>>> { UiState.Success(it) }
        .catch { err ->
            val root = unwrapFirestoreError(err)
            emit(UiState.Error(root.message ?: "Unable to load members"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val liveRooms: StateFlow<UiState<List<LiveRoom>>> = liveRoomRepository.observeLiveRooms(currentUserId)
        .map<List<LiveRoom>, UiState<List<LiveRoom>>> { UiState.Success(it) }
        .catch { err ->
            val root = unwrapFirestoreError(err)
            emit(UiState.Error(root.message ?: "Unable to load live rooms"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val conversations: StateFlow<List<Conversation>> = messagingRepository.observeConversations(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val friendRequests: StateFlow<List<FriendRequest>> = userRepository.observeFriendRequests(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val notifications: StateFlow<List<NotificationItem>> = userRepository.observeNotifications(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val blockedUsers: StateFlow<List<BlockedUser>> = userRepository.observeBlockedUsers(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val wallet: StateFlow<Wallet?> = economyRepository.observeWallet(currentUserId)
        .catch { emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val transactions: StateFlow<List<WalletTransaction>> = economyRepository.observeTransactions(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val giftCatalog: StateFlow<List<GiftCatalogItem>> = economyRepository.observeGifts()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val coinPackages: StateFlow<List<CoinPackage>> = economyRepository.observeCoinPackages()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val vipPackages: StateFlow<List<VipPackage>> = economyRepository.observeVipPackages()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val dailyTasks: StateFlow<List<DailyTask>> = economyRepository.observeDailyTasks()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val weeklyLeaderboard: StateFlow<List<LeaderboardEntry>> = economyRepository.observeLeaderboard("weekly")
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val monthlyLeaderboard: StateFlow<List<LeaderboardEntry>> = economyRepository.observeLeaderboard("monthly")
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myHostApplications: StateFlow<List<HostApplication>> = economyRepository.observeMyHostApplications(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeAgencies: StateFlow<List<Agency>> = economyRepository.observeActiveAgencies()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val ownedAgencies: StateFlow<List<Agency>> = economyRepository.observeOwnedAgencies(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val bdAgencies: StateFlow<List<Agency>> = economyRepository.observeBdAgencies(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myAgencyApplications: StateFlow<List<AgencyApplication>> = economyRepository.observeMyAgencyApplications(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myReports: StateFlow<List<ModerationReport>> = userRepository.observeMyReports(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val giftsSent: StateFlow<List<GiftTransaction>> = economyRepository.observeGiftTransactionsSent(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val giftsReceived: StateFlow<List<GiftTransaction>> = economyRepository.observeGiftTransactionsReceived(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val economyStats: StateFlow<EconomyStats> = combine(giftsSent, giftsReceived) { sent, received ->
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        EconomyMath.computeEconomyStats(sent, received, cal.timeInMillis)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        EconomyStats(0L, 0L, 0L, 0L, 0L, 0L)
    )

    val vipMembership: StateFlow<VipMembership?> = economyRepository.observeVipMembership(currentUserId)
        .catch { emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val vipHistory: StateFlow<List<VipHistoryEntry>> = economyRepository.observeVipHistory(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val levelConfigs: StateFlow<List<LevelConfig>> = economyRepository.observeLevelConfigs()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val achievements: StateFlow<List<AchievementRecord>> = economyRepository.observeAchievements(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myPurchases: StateFlow<List<PurchaseRecord>> = economyRepository.observeMyPurchases(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // --- Admin streams (observed lazily from AdminConsoleScreen only) ---
    val adminHostApps: StateFlow<List<HostApplication>> = economyRepository.observeAllHostApplications()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminAgencyApps: StateFlow<List<AgencyApplication>> = economyRepository.observeAllAgencyApplications()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminReports: StateFlow<List<ModerationReport>> = economyRepository.observeAllReports()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminAuditLogs: StateFlow<List<AdminAuditLog>> = economyRepository.observeAuditLogs()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminCoinPackages: StateFlow<List<CoinPackage>> = economyRepository.observeAllCoinPackagesForAdmin()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminGifts: StateFlow<List<GiftCatalogItem>> = economyRepository.observeAllGiftsForAdmin()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminVipPackages: StateFlow<List<VipPackage>> = economyRepository.observeAllVipPackagesForAdmin()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminPurchases: StateFlow<List<PurchaseRecord>> = economyRepository.observeAllPurchasesForAdmin()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminAllTransactions: StateFlow<List<WalletTransaction>> = economyRepository.observeAllTransactionsForAdmin()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminPromoCampaigns: StateFlow<List<PromoCampaign>> = economyRepository.observePromoCampaigns(adminAll = true)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminSuspiciousFlags: StateFlow<List<SuspiciousActivityFlag>> = economyRepository.observeSuspiciousActivities()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // --- Phase 4 Business Ecosystem Streams ---
    val hostProfile: StateFlow<HostProfile?> = businessRepository.observeHostProfile(currentUserId)
        .catch { emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val hostPerformance: StateFlow<List<HostPerformance>> = businessRepository.observeHostPerformance(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allAgencies: StateFlow<List<Agency>> = businessRepository.observeAllAgencies()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myManagerRoles: StateFlow<List<AgencyManager>> = businessRepository.observeMyManagerRoles(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val managedAgencies: StateFlow<List<Agency>> = combine(allAgencies, myManagerRoles) { agencies, roles ->
        val ids = roles.map { it.agencyId }.toSet()
        agencies.filter { it.id in ids }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _selectedAgencyId = MutableStateFlow("")
    fun selectBusinessAgency(agencyId: String) {
        if (agencyId.isNotBlank()) _selectedAgencyId.value = agencyId
    }

    val selectedAgencyMembers: StateFlow<List<AgencyMember>> = _selectedAgencyId
        .flatMapLatest { id -> businessRepository.observeAgencyMembers(id) }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val selectedAgencyManagers: StateFlow<List<AgencyManager>> = _selectedAgencyId
        .flatMapLatest { id -> businessRepository.observeAgencyManagers(id) }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val selectedAgencyHostApps: StateFlow<List<HostApplication>> = _selectedAgencyId
        .flatMapLatest { id -> businessRepository.observeHostApplicationsForAgency(id) }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val selectedAgencyPerformance: StateFlow<List<AgencyPerformance>> = _selectedAgencyId
        .flatMapLatest { id -> businessRepository.observeAgencyPerformance(id) }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val selectedAgencyRecruitments: StateFlow<List<RecruitmentRecord>> = _selectedAgencyId
        .flatMapLatest { id -> businessRepository.observeRecruitmentRecords(id) }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val bdProfile: StateFlow<BusinessDeveloper?> = businessRepository.observeBdProfile(currentUserId)
        .catch { emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val bdAssignments: StateFlow<List<BDAgencyAssignment>> = businessRepository.observeBdAssignments(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val bdRecommendedApps: StateFlow<List<AgencyApplication>> = businessRepository.observeRecommendedAgencyAppsByBd(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val businessAnnouncements: StateFlow<List<BusinessAnnouncement>> = businessRepository.observeBusinessAnnouncements()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminBds: StateFlow<List<BusinessDeveloper>> = businessRepository.observeAllBds()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminBdAssignments: StateFlow<List<BDAgencyAssignment>> = businessRepository.observeAllBdAssignments()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val businessAuditLogs: StateFlow<List<BusinessAuditLog>> = businessRepository.observeBusinessAuditLogs()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // --- Phase 5 Super Admin Streams & Session Lock ---
    private val _adminSessionVerifiedAtMs = MutableStateFlow(0L)
    val adminSessionVerifiedAtMs: StateFlow<Long> = _adminSessionVerifiedAtMs.asStateFlow()

    fun markAdminSessionVerified() {
        _adminSessionVerifiedAtMs.value = System.currentTimeMillis()
    }

    fun lockAdminSession() {
        _adminSessionVerifiedAtMs.value = 0L
    }

    fun effectiveAdminRole(profile: UserProfile?): UserRole =
        if (isBootstrapAdmin) UserRole.SUPER_ADMIN else UserRole.safeParse(profile?.role)

    val adminAllUsers: StateFlow<List<UserProfile>> = superAdminRepository.observeAllUsersForAdmin()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminAllRooms: StateFlow<List<LiveRoom>> = superAdminRepository.observeAllRoomsForAdmin()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminAllHosts: StateFlow<List<HostProfile>> = superAdminRepository.observeAllHostsForAdmin()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminAllGiftTxs: StateFlow<List<GiftTransaction>> = superAdminRepository.observeAllGiftTransactionsForAdmin()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminExtendedReports: StateFlow<List<ExtendedReport>> = superAdminRepository.observeExtendedReports()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminStructuredLogs: StateFlow<List<StructuredAuditLog>> = superAdminRepository.observeStructuredAuditLogs()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val platformSettings: StateFlow<PlatformSettings> = superAdminRepository.observePlatformSettings()
        .catch { emit(PlatformSettings()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PlatformSettings())

    val adminNotifLogs: StateFlow<List<AdminNotificationLog>> = superAdminRepository.observeAdminNotifications()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminExports: StateFlow<List<DataExportRecord>> = superAdminRepository.observeDataExports()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminRegistry: StateFlow<List<AdminRegistryEntry>> = superAdminRepository.observeAdminRegistry()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun canAccessAdmin(profile: UserProfile?): Boolean =
        AdminLogic.canAccessAdminConsole(UserRole.safeParse(profile?.role), isBootstrapAdmin)

    fun isSuperAdmin(profile: UserProfile?): Boolean =
        isBootstrapAdmin || UserRole.safeParse(profile?.role).isSuperAdmin

    fun unreadNotificationCount(items: List<NotificationItem>): Int =
        items.count { !it.readFlag }

    fun updateProfile(
        displayName: String,
        username: String,
        bio: String,
        country: String,
        language: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            userRepository.updateProfile(displayName, username, bio, country, language)
                .onSuccess {
                    _toastMessage.value = "Profile updated"
                    onDone()
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to update profile" }
        }
    }

    fun createLiveRoom(
        title: String,
        description: String,
        announcement: String,
        category: String,
        coverKey: String,
        seatCount: Int,
        privateRoom: Boolean,
        roomPassword: String,
        language: String,
        country: String,
        profile: UserProfile?,
        onCreated: (String) -> Unit,
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val hostName = profile?.displayName ?: Firebase.auth.currentUser?.displayName ?: "Host"
            val hostAvatar = profile?.avatarUrl ?: Firebase.auth.currentUser?.photoUrl?.toString().orEmpty()
            liveRoomRepository.createRoom(
                title = title,
                description = description,
                announcement = announcement,
                category = category,
                coverKey = coverKey,
                seatCount = seatCount,
                privateRoom = privateRoom,
                roomPassword = roomPassword,
                language = language,
                country = country,
                hostName = hostName,
                hostAvatarUrl = hostAvatar
            ).onSuccess { roomId ->
                _toastMessage.value = "Room is live!"
                onCreated(roomId)
            }.onFailure {
                val msg = it.localizedMessage ?: "Unable to create room"
                _toastMessage.value = msg
                onError(msg)
            }
        }
    }

    fun findRoomByCodeOrId(codeOrId: String, onFound: (String) -> Unit) {
        viewModelScope.launch {
            liveRoomRepository.findRoomByCodeOrId(codeOrId)
                .onSuccess { room ->
                    if (room == null) {
                        _toastMessage.value = "Room not found or no longer live"
                    } else if (room.status != "LIVE") {
                        _toastMessage.value = "This room has already closed"
                    } else {
                        onFound(room.id)
                    }
                }
                .onFailure {
                    _toastMessage.value = it.localizedMessage ?: "Unable to find room"
                }
        }
    }

    fun startConversation(other: UserProfile, myProfile: UserProfile?, onReady: (String) -> Unit) {
        viewModelScope.launch {
            val myName = myProfile?.displayName ?: Firebase.auth.currentUser?.displayName ?: "Me"
            messagingRepository.getOrCreateConversation(other.userId, myName, other.displayName)
                .onSuccess(onReady)
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Unable to open chat" }
        }
    }

    fun sendFriendRequest(targetId: String, myProfile: UserProfile?) {
        viewModelScope.launch {
            val myName = myProfile?.displayName ?: Firebase.auth.currentUser?.displayName ?: "Member"
            val myAvatar = myProfile?.avatarUrl ?: Firebase.auth.currentUser?.photoUrl?.toString().orEmpty()
            userRepository.sendFriendRequest(targetId, myName, myAvatar)
                .onSuccess { _toastMessage.value = "Friend request sent" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not send request" }
        }
    }

    fun respondFriendRequest(requestId: String, accept: Boolean) {
        viewModelScope.launch {
            userRepository.respondFriendRequest(requestId, accept)
                .onSuccess { _toastMessage.value = if (accept) "Request accepted" else "Request declined" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to respond" }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch { userRepository.markNotificationRead(notificationId) }
    }

    fun submitReport(targetId: String, targetType: String, reason: String, details: String) {
        viewModelScope.launch {
            userRepository.submitReport(targetId, targetType, reason, details)
                .onSuccess { _toastMessage.value = "Report submitted to moderation team" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Report failed" }
        }
    }

    fun blockUser(targetId: String, targetName: String) {
        viewModelScope.launch {
            userRepository.blockUser(targetId, targetName)
                .onSuccess { _toastMessage.value = "User blocked" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Block failed" }
        }
    }

    fun unblockUser(blockDocId: String) {
        viewModelScope.launch {
            userRepository.unblockUser(blockDocId)
                .onSuccess { _toastMessage.value = "User unblocked" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Unblock failed" }
        }
    }

    fun submitHostApplication(
        displayName: String,
        experience: String,
        category: String,
        schedule: String,
        agencyId: String
    ) {
        viewModelScope.launch {
            economyRepository.submitHostApplication(displayName, experience, category, schedule, agencyId)
                .onSuccess { _toastMessage.value = "Host application submitted" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Application failed" }
        }
    }

    fun submitAgencyApplication(name: String, desc: String, region: String, note: String) {
        viewModelScope.launch {
            economyRepository.submitAgencyApplication(name, desc, region, note)
                .onSuccess { _toastMessage.value = "Agency application submitted" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Agency application failed" }
        }
    }

    fun reviewHostApp(app: HostApplication, approve: Boolean) {
        viewModelScope.launch {
            economyRepository.reviewHostApplication(app, approve)
                .onSuccess { _toastMessage.value = if (approve) "Host approved" else "Host rejected" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Action failed" }
        }
    }

    fun reviewAgencyApp(app: AgencyApplication, approve: Boolean) {
        viewModelScope.launch {
            economyRepository.reviewAgencyApplication(app, approve)
                .onSuccess { _toastMessage.value = if (approve) "Agency approved" else "Agency rejected" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Action failed" }
        }
    }

    fun resolveReport(reportId: String, status: String) {
        viewModelScope.launch {
            economyRepository.resolveReport(reportId, status)
                .onSuccess { _toastMessage.value = "Report marked $status" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Action failed" }
        }
    }

    fun adminCloseRoom(roomId: String, title: String) {
        viewModelScope.launch {
            economyRepository.adminCloseRoom(roomId, title)
                .onSuccess { _toastMessage.value = "Room closed" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Action failed" }
        }
    }

    // --- Phase 3 Virtual Economy Actions ---
    fun verifyPlayPurchase(
        productId: String,
        purchaseToken: String,
        orderId: String,
        isSubscription: Boolean,
        onVerified: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            economyRepository.verifyPlayPurchaseOnBackend(productId, purchaseToken, orderId, isSubscription)
                .onSuccess { msg ->
                    _toastMessage.value = msg
                    onVerified(true, msg)
                }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: "Purchase verification failed."
                    _toastMessage.value = msg
                    onVerified(false, msg)
                }
        }
    }

    fun redeemVipWithCoins(packageId: String) {
        viewModelScope.launch {
            economyRepository.redeemVipWithCoins(packageId)
                .onSuccess { _toastMessage.value = it }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "VIP redemption failed" }
        }
    }

    fun claimDailyTask(taskId: String) {
        viewModelScope.launch {
            economyRepository.claimDailyTask(taskId)
                .onSuccess { _toastMessage.value = it }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Reward claim failed" }
        }
    }

    fun saveCoinPackage(pkg: CoinPackage) {
        viewModelScope.launch {
            economyRepository.saveCoinPackage(pkg)
                .onSuccess { _toastMessage.value = "Coin package saved" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to save package" }
        }
    }

    fun toggleCoinPackage(packageId: String, active: Boolean) {
        viewModelScope.launch {
            economyRepository.toggleCoinPackageActive(packageId, active)
                .onSuccess { _toastMessage.value = if (active) "Package activated" else "Package deactivated" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Update failed" }
        }
    }

    fun saveGift(gift: GiftCatalogItem) {
        viewModelScope.launch {
            economyRepository.saveGift(gift)
                .onSuccess { _toastMessage.value = "Gift saved" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to save gift" }
        }
    }

    fun toggleGift(giftId: String, active: Boolean) {
        viewModelScope.launch {
            economyRepository.toggleGiftActive(giftId, active)
                .onSuccess { _toastMessage.value = if (active) "Gift activated" else "Gift hidden" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Update failed" }
        }
    }

    fun deleteGift(giftId: String) {
        viewModelScope.launch {
            economyRepository.deleteGift(giftId)
                .onSuccess { _toastMessage.value = "Gift deleted" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Delete failed" }
        }
    }

    fun saveVipPackage(pkg: VipPackage) {
        viewModelScope.launch {
            economyRepository.saveVipPackage(pkg)
                .onSuccess { _toastMessage.value = "VIP tier saved" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to save VIP tier" }
        }
    }

    fun savePromoCampaign(campaign: PromoCampaign) {
        viewModelScope.launch {
            economyRepository.savePromoCampaign(campaign)
                .onSuccess { _toastMessage.value = "Promo campaign saved" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to save promo" }
        }
    }

    fun resolveSuspiciousFlag(flagId: String, status: String) {
        viewModelScope.launch {
            economyRepository.resolveSuspiciousFlag(flagId, status)
                .onSuccess { _toastMessage.value = "Flag marked $status" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Update failed" }
        }
    }

    fun adminAdjustWallet(targetUid: String, amount: Long, reason: String, isCredit: Boolean) {
        viewModelScope.launch {
            economyRepository.adminAdjustWallet(targetUid, amount, reason, isCredit)
                .onSuccess { _toastMessage.value = it }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Wallet adjustment failed" }
        }
    }

    fun adminTransferPromo(targetUid: String, campaignId: String, amount: Long, reason: String) {
        viewModelScope.launch {
            economyRepository.adminTransferPromoCoins(targetUid, campaignId, amount, reason)
                .onSuccess { _toastMessage.value = it }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Promo transfer failed" }
        }
    }

    fun adminReconcileWallet(targetUid: String) {
        viewModelScope.launch {
            economyRepository.adminReconcileWallet(targetUid)
                .onSuccess { _toastMessage.value = it }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Reconciliation failed" }
        }
    }

    // --- Phase 4 Business Ecosystem Actions ---
    fun submitHostApplicationFull(
        fullName: String,
        username: String,
        country: String,
        language: String,
        ageEligible: Boolean,
        experience: String,
        introduction: String,
        avatarUrl: String,
        category: String,
        schedule: String,
        agencyId: String,
        agencyName: String
    ) {
        viewModelScope.launch {
            businessRepository.submitHostApplicationFull(
                existingApps = myHostApplications.value,
                displayName = fullName,
                username = username,
                country = country,
                language = language,
                ageEligible = ageEligible,
                experience = experience,
                introduction = introduction,
                avatarUrl = avatarUrl,
                preferredCategory = category,
                sampleSchedule = schedule,
                agencyId = agencyId,
                agencyName = agencyName
            ).onSuccess {
                _toastMessage.value = "Host application submitted"
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Host application failed"
            }
        }
    }

    fun submitAgencyApplicationFull(
        name: String,
        ownerName: String,
        desc: String,
        logoUrl: String,
        region: String,
        country: String,
        contactDetails: String,
        businessInfo: String,
        declarationAccepted: Boolean,
        recommendedByBdId: String = ""
    ) {
        viewModelScope.launch {
            businessRepository.submitAgencyApplicationFull(
                existingApps = myAgencyApplications.value,
                agencyName = name,
                ownerName = ownerName,
                description = desc,
                logoUrl = logoUrl,
                region = region,
                country = country,
                contactDetails = contactDetails,
                businessInfo = businessInfo,
                declarationAccepted = declarationAccepted,
                recommendedByBdId = recommendedByBdId
            ).onSuccess {
                _toastMessage.value = if (recommendedByBdId.isNotBlank()) "Agency lead submitted" else "Agency registration submitted"
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Agency registration failed"
            }
        }
    }

    fun startDirectChatWithUserId(targetUserId: String, targetName: String, myProfile: UserProfile?, onReady: (String) -> Unit) {
        viewModelScope.launch {
            val myName = myProfile?.displayName ?: Firebase.auth.currentUser?.displayName ?: "Member"
            messagingRepository.getOrCreateConversation(targetUserId, myName, targetName)
                .onSuccess(onReady)
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Unable to open agency chat" }
        }
    }

    fun reviewHostAppViaBackend(applicationId: String, decision: String, reason: String) {
        viewModelScope.launch {
            businessRepository.reviewHostAppViaBackend(applicationId, decision, reason)
                .onSuccess { _toastMessage.value = it }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Review failed" }
        }
    }

    fun reviewAgencyAppViaBackend(applicationId: String, decision: String, reason: String) {
        viewModelScope.launch {
            businessRepository.reviewAgencyAppViaBackend(applicationId, decision, reason)
                .onSuccess { _toastMessage.value = it }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Agency review failed" }
        }
    }

    fun recruitAgencyHost(agencyId: String, targetUid: String, note: String) {
        viewModelScope.launch {
            businessRepository.recruitHost(agencyId, targetUid, note)
                .onSuccess { _toastMessage.value = it }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Recruitment failed" }
        }
    }

    fun removeAgencyMember(agencyId: String, targetUid: String, reason: String) {
        viewModelScope.launch {
            businessRepository.removeMember(agencyId, targetUid, reason)
                .onSuccess { _toastMessage.value = it }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Removal failed" }
        }
    }

    fun assignAgencyManager(agencyId: String, targetUid: String) {
        viewModelScope.launch {
            businessRepository.assignManager(agencyId, targetUid)
                .onSuccess { _toastMessage.value = it }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Assign manager failed" }
        }
    }

    fun revokeAgencyManager(agencyId: String, targetUid: String) {
        viewModelScope.launch {
            businessRepository.revokeManager(agencyId, targetUid)
                .onSuccess { _toastMessage.value = it }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Revoke failed" }
        }
    }

    fun registerBd(targetUid: String, country: String, contactInfo: String) {
        viewModelScope.launch {
            businessRepository.registerBd(targetUid, country, contactInfo)
                .onSuccess { _toastMessage.value = it }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "BD appointment failed" }
        }
    }

    fun assignBdToAgency(agencyId: String, bdUserId: String) {
        viewModelScope.launch {
            businessRepository.assignBdToAgency(agencyId, bdUserId)
                .onSuccess { _toastMessage.value = it }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "BD assignment failed" }
        }
    }

    fun setAgencySuspended(agencyId: String, suspend: Boolean, reason: String) {
        viewModelScope.launch {
            businessRepository.setAgencySuspended(agencyId, suspend, reason)
                .onSuccess { _toastMessage.value = it }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Status update failed" }
        }
    }

    fun restoreBusinessAccount(targetUid: String, agencyId: String) {
        viewModelScope.launch {
            businessRepository.restoreAccount(targetUid, agencyId)
                .onSuccess { _toastMessage.value = it }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Account restore failed" }
        }
    }

    fun sendBusinessAnnouncement(audienceType: String, targetAgencyId: String, title: String, body: String) {
        viewModelScope.launch {
            businessRepository.sendAnnouncement(audienceType, targetAgencyId, title, body)
                .onSuccess { _toastMessage.value = it }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Announcement failed" }
        }
    }

    // --- Phase 5 Super Admin Actions ---
    fun adminAssignRole(targetUid: String, newRole: String, reason: String) {
        viewModelScope.launch {
            superAdminRepository.assignRole(targetUid, newRole, reason)
                .onSuccess { _toastMessage.value = it }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Role assignment failed" }
        }
    }

    fun adminPerformUserAction(targetUid: String, action: String, reason: String) {
        viewModelScope.launch {
            superAdminRepository.performUserAction(targetUid, action, reason)
                .onSuccess { _toastMessage.value = it }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "User action failed" }
        }
    }

    fun adminReverseTransaction(txId: String, reason: String) {
        viewModelScope.launch {
            superAdminRepository.reverseTransaction(txId, reason)
                .onSuccess { _toastMessage.value = it }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Reversal failed" }
        }
    }

    fun adminUpdateReport(reportId: String, status: String, notes: String, resolutionAction: String) {
        viewModelScope.launch {
            superAdminRepository.updateReport(reportId, status, notes, resolutionAction)
                .onSuccess { _toastMessage.value = it }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Report update failed" }
        }
    }

    fun adminTransferAgencyOwner(agencyId: String, newOwnerId: String, reason: String) {
        viewModelScope.launch {
            superAdminRepository.transferAgencyOwner(agencyId, newOwnerId, reason)
                .onSuccess { _toastMessage.value = it }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Transfer failed" }
        }
    }

    fun adminUpdateBdStatus(bdUserId: String, status: String, reason: String) {
        viewModelScope.launch {
            superAdminRepository.updateBdStatus(bdUserId, status, reason)
                .onSuccess { _toastMessage.value = it }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "BD status update failed" }
        }
    }

    fun adminUnassignBd(agencyId: String, bdUserId: String) {
        viewModelScope.launch {
            superAdminRepository.unassignBd(agencyId, bdUserId)
                .onSuccess { _toastMessage.value = it }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Unassign failed" }
        }
    }

    fun adminReassignHostAgency(hostUserId: String, agencyId: String, reason: String) {
        viewModelScope.launch {
            superAdminRepository.reassignHostAgency(hostUserId, agencyId, reason)
                .onSuccess { _toastMessage.value = it }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Reassign failed" }
        }
    }

    fun adminSavePlatformSettings(settings: PlatformSettings) {
        viewModelScope.launch {
            superAdminRepository.updatePlatformSettings(settings)
                .onSuccess { _toastMessage.value = it }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Settings update failed" }
        }
    }

    fun adminBroadcastNotification(
        title: String,
        body: String,
        category: String,
        audienceType: String,
        targetRole: String,
        targetIds: List<String>
    ) {
        viewModelScope.launch {
            superAdminRepository.broadcastNotification(title, body, category, audienceType, targetRole, targetIds)
                .onSuccess { _toastMessage.value = it }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Broadcast failed" }
        }
    }

    fun adminLogDataExport(exportType: String, recordCount: Int) {
        viewModelScope.launch {
            superAdminRepository.logDataExport(exportType, recordCount)
                .onSuccess { _toastMessage.value = it }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Export audit log failed" }
        }
    }
}
