package com.example.data.models

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserPrivate(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val dateOfBirth: String = "",
    val termsAccepted: Boolean = false,
    val privacyAccepted: Boolean = false,
    val ageVerified: Boolean = false,
    val notificationsEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val numericId: String = "",
    val username: String = "",
    val displayName: String = "",
    val avatarUrl: String = "",
    val coverUrl: String = "",
    val bio: String = "",
    val country: String = "Global",
    val language: String = "English",
    val role: String = "USER",
    val level: Long = 1L,
    val xp: Long = 0L,
    val vipTier: String = "NONE",
    val vipExpiresAt: Timestamp? = null,
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val giftsReceivedCount: Long = 0L,
    val onlineStatus: String = "online",
    val profileVisible: Boolean = true,
    val hostApproved: Boolean = false,
    val agencyId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Wallet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val coinBalance: Long = 0L,
    val bonusBalance: Long = 0L,
    val totalPurchased: Long = 0L,
    val totalSpent: Long = 0L,
    val totalReceived: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "",
    val amount: Long = 0L,
    val previousBalance: Long = 0L,
    val newBalance: Long = 0L,
    val status: String = "COMPLETED",
    val referenceId: String = "",
    val description: String = "",
    val currency: String = "COINS",
    val channel: String = "SYSTEM",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GiftCatalogItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = "Basic",
    val coinPrice: Long = 0L,
    val imageUrl: String = "",
    val animationType: String = "FLOAT",
    val animationTier: String = "BASIC",
    val soundEffectKey: String = "chime_soft",
    val sortOrder: Long = 0L,
    val active: Boolean = true
)

@Keep
@IgnoreExtraProperties
data class GiftTransaction(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val giftId: String = "",
    val giftName: String = "",
    val giftCategory: String = "Basic",
    val animationTier: String = "BASIC",
    val senderId: String = "",
    val senderName: String = "",
    val receiverId: String = "",
    val receiverName: String = "",
    val quantity: Long = 1L,
    val totalCoins: Long = 0L,
    val senderNewBalance: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CoinPackage(
    @DocumentId val id: String = "",
    val name: String = "",
    val coins: Long = 0L,
    val bonusCoins: Long = 0L,
    val priceLabel: String = "",
    val priceAmountMicros: Long = 0L,
    val currency: String = "USD",
    val playProductId: String = "",
    val badge: String = "",
    val sortOrder: Long = 0L,
    val promotional: Boolean = false,
    val active: Boolean = true
)

@Keep
@IgnoreExtraProperties
data class VipPackage(
    @DocumentId val id: String = "",
    val tier: String = "SILVER",
    val title: String = "",
    val durationDays: Long = 30L,
    val coinPrice: Long = 0L,
    val playProductId: String = "",
    val perks: String = "",
    val frameKey: String = "silver_halo",
    val entryEffectKey: String = "glint",
    val themeKey: String = "obsidian",
    val badgeColorHex: String = "#D6B26E",
    val exclusiveGiftsOnly: Boolean = false,
    val sortOrder: Long = 0L,
    val active: Boolean = true
)

@Keep
@IgnoreExtraProperties
data class VipMembership(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tier: String = "NONE",
    val status: String = "EXPIRED",
    val source: String = "PLAY_BILLING",
    val playProductId: String = "",
    val startedAt: Timestamp? = null,
    val expiresAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VipHistoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tier: String = "SILVER",
    val action: String = "ACTIVATED",
    val source: String = "PLAY_BILLING",
    val durationDays: Long = 30L,
    val coinCost: Long = 0L,
    val referenceId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LevelConfig(
    @DocumentId val id: String = "",
    val level: Long = 1L,
    val requiredXp: Long = 0L,
    val badgeTitle: String = "",
    val perkSummary: String = ""
)

@Keep
@IgnoreExtraProperties
data class AchievementRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val achievementKey: String = "",
    val title: String = "",
    val description: String = "",
    val xpReward: Long = 0L,
    @ServerTimestamp val unlockedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PurchaseRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productType: String = "COINS",
    val productId: String = "",
    val packageId: String = "",
    val orderId: String = "",
    val purchaseTokenHash: String = "",
    val coinsCredited: Long = 0L,
    val bonusCredited: Long = 0L,
    val amountLabel: String = "",
    val currency: String = "USD",
    val status: String = "PENDING",
    val verificationNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PromoCampaign(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val bonusCoins: Long = 0L,
    val maxClaims: Long = 100L,
    val claimedCount: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SuspiciousActivityFlag(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "LEDGER_MISMATCH",
    val severity: String = "MEDIUM",
    val summary: String = "",
    val referenceId: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyTask(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val rewardCoins: Long = 0L,
    val taskType: String = "CHECK_IN",
    val active: Boolean = true
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val targetId: String = "",
    val displayName: String = "",
    val avatarUrl: String = "",
    val category: String = "USERS",
    val period: String = "weekly",
    val score: Long = 0L,
    val rank: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class LiveRoom(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val hostId: String = "",
    val hostName: String = "",
    val hostAvatarUrl: String = "",
    val title: String = "",
    val description: String = "",
    val announcement: String = "",
    val category: String = "Lounge",
    val coverKey: String = "lounge",
    val privateRoom: Boolean = false,
    val passwordProtected: Boolean = false,
    val seatCount: Long = 8L,
    val status: String = "LIVE",
    val participantCount: Long = 1L,
    val language: String = "English",
    val country: String = "Global",
    val tags: List<String> = emptyList(),
    val liveKitRoomName: String = "",
    val moderatorIds: List<String> = emptyList(),
    @ServerTimestamp val lastHeartbeatAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomParticipant(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val roomHostId: String = "",
    val userId: String = "",
    val displayName: String = "",
    val avatarUrl: String = "",
    val role: String = "LISTENER",
    val muted: Boolean = true,
    val connected: Boolean = true,
    @ServerTimestamp val joinedAt: Timestamp? = null,
    @ServerTimestamp val lastSeenAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomSeat(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val roomHostId: String = "",
    val seatIndex: Long = 0L,
    val occupied: Boolean = false,
    val locked: Boolean = false,
    val userId: String = "",
    val username: String = "",
    val avatarUrl: String = "",
    val muted: Boolean = true,
    val speaking: Boolean = false,
    val seatRole: String = "EMPTY",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomSeatRequest(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val roomHostId: String = "",
    val requesterId: String = "",
    val requesterName: String = "",
    val requesterAvatarUrl: String = "",
    val seatIndex: Long = 0L,
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderAvatarUrl: String = "",
    val text: String = "",
    val messageType: String = "CHAT",
    val giftId: String = "",
    val giftName: String = "",
    val giftQuantity: Long = 0L,
    val animationTier: String = "BASIC",
    val soundEffectKey: String = "chime_soft",
    val recipientName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomModerationAction(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val actorId: String = "",
    val actorName: String = "",
    val targetUserId: String = "",
    val targetUserName: String = "",
    val actionType: String = "",
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomBan(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val roomHostId: String = "",
    val bannedUserId: String = "",
    val bannedUserName: String = "",
    val bannedById: String = "",
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val participantIds: List<String> = emptyList(),
    val participantNames: Map<String, String> = emptyMap(),
    val lastMessage: String = "",
    val lastSenderId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DirectMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val senderId: String = "",
    val participantIds: List<String> = emptyList(),
    val text: String = "",
    val readFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendRequest(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val receiverId: String = "",
    val senderName: String = "",
    val senderAvatarUrl: String = "",
    val participantIds: List<String> = emptyList(),
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = "SYSTEM",
    val readFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HostApplication(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val username: String = "",
    val country: String = "Global",
    val language: String = "English",
    val ageEligible: Boolean = true,
    val experience: String = "",
    val introduction: String = "",
    val avatarUrl: String = "",
    val preferredCategory: String = "Music",
    val sampleSchedule: String = "",
    val agencyId: String = "",
    val agencyName: String = "",
    val status: String = "PENDING",
    val rejectionReason: String = "",
    val reviewedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Agency(
    @DocumentId val id: String = "",
    val agencyCode: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val name: String = "",
    val description: String = "",
    val logoUrl: String = "",
    val region: String = "Global",
    val country: String = "Global",
    val contactDetails: String = "",
    val businessInfo: String = "",
    val bdId: String = "",
    val status: String = "ACTIVE",
    val memberCount: Long = 0L,
    val activeHostCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AgencyApplication(
    @DocumentId val id: String = "",
    val agencyCode: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val agencyName: String = "",
    val description: String = "",
    val logoUrl: String = "",
    val region: String = "Global",
    val country: String = "Global",
    val contactNote: String = "",
    val contactDetails: String = "",
    val businessInfo: String = "",
    val declarationAccepted: Boolean = false,
    val recommendedByBdId: String = "",
    val status: String = "PENDING",
    val rejectionReason: String = "",
    val reviewedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ModerationReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetId: String = "",
    val targetType: String = "USER",
    val reason: String = "",
    val details: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BlockedUser(
    @DocumentId val id: String = "",
    val userId: String = "",
    val blockedUserId: String = "",
    val blockedUserName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminAuditLog(
    @DocumentId val id: String = "",
    val adminId: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
