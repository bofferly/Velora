package com.example.feature.live

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.audio.LiveAudioEngine
import com.example.core.network.LiveKitTokenRequest
import com.example.core.network.SendGiftRequest
import com.example.core.network.VeloraBackendClient
import com.example.core.network.VerifyRoomAccessRequest
import com.example.core.network.unwrapFirestoreError
import com.example.data.models.GiftCatalogItem
import com.example.data.models.LiveRoom
import com.example.data.models.RoomBan
import com.example.data.models.RoomMessage
import com.example.data.models.RoomModerationAction
import com.example.data.models.RoomParticipant
import com.example.data.models.RoomSeat
import com.example.data.models.RoomSeatRequest
import com.example.data.models.UserProfile
import com.example.data.repositories.LiveRoomRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.UUID

class LiveRoomViewModel(
    private val roomRepository: LiveRoomRepository,
    val roomId: String,
    val currentUserId: String
) : ViewModel() {

    private val _roomError = MutableStateFlow<String?>(null)
    val roomError: StateFlow<String?> = _roomError.asStateFlow()

    private val _toastNotice = MutableStateFlow<String?>(null)
    val toastNotice: StateFlow<String?> = _toastNotice.asStateFlow()

    private val _busySeatIndices = MutableStateFlow<Set<Int>>(emptySet())
    val busySeatIndices: StateFlow<Set<Int>> = _busySeatIndices.asStateFlow()

    private val _isBanned = MutableStateFlow(false)
    val isBanned: StateFlow<Boolean> = _isBanned.asStateFlow()

    private val _accessGranted = MutableStateFlow(false)
    val accessGranted: StateFlow<Boolean> = _accessGranted.asStateFlow()

    private val _passwordPromptNeeded = MutableStateFlow(false)
    val passwordPromptNeeded: StateFlow<Boolean> = _passwordPromptNeeded.asStateFlow()

    private val _passwordError = MutableStateFlow<String?>(null)
    val passwordError: StateFlow<String?> = _passwordError.asStateFlow()

    private val _activeGiftEvent = MutableStateFlow<RoomMessage?>(null)
    val activeGiftEvent: StateFlow<RoomMessage?> = _activeGiftEvent.asStateFlow()

    private val _sendingGift = MutableStateFlow(false)
    val sendingGift: StateFlow<Boolean> = _sendingGift.asStateFlow()

    private val seenGiftIds = mutableSetOf<String>()
    private val giftQueue = ArrayDeque<RoomMessage>()
    private var giftPlaybackActive = false
    private var hasJoinedRoom = false
    private var lastVerifiedPassword = ""

    val room: StateFlow<LiveRoom?> = roomRepository.observeRoom(roomId)
        .catch { err ->
            val root = unwrapFirestoreError(err)
            _roomError.value = root.message
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val participants: StateFlow<List<RoomParticipant>> = roomRepository.observeParticipants(roomId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val seats: StateFlow<List<RoomSeat>> = roomRepository.observeSeats(roomId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val seatRequests: StateFlow<List<RoomSeatRequest>> = roomRepository.observeSeatRequests(roomId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val messages: StateFlow<List<RoomMessage>> = roomRepository.observeRoomMessages(roomId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val bans: StateFlow<List<RoomBan>> = roomRepository.observeRoomBans(roomId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val moderationActions: StateFlow<List<RoomModerationAction>> = roomRepository.observeModerationActions(roomId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        viewModelScope.launch {
            messages.collect { list ->
                list.filter { it.messageType == "GIFT" && it.id.isNotBlank() }
                    .forEach { giftMsg ->
                        if (seenGiftIds.add(giftMsg.id)) {
                            giftQueue.addLast(giftMsg)
                        }
                    }
                drainGiftQueue()
            }
        }
    }

    private fun drainGiftQueue() {
        if (giftPlaybackActive) return
        val next = giftQueue.removeFirstOrNull() ?: return
        giftPlaybackActive = true
        viewModelScope.launch {
            _activeGiftEvent.value = next
            val durationMs = when (next.animationTier.uppercase()) {
                "LUXURY" -> 3800L
                "PREMIUM" -> 3200L
                else -> 2600L
            }
            delay(durationMs)
            _activeGiftEvent.value = null
            giftPlaybackActive = false
            delay(250L)
            drainGiftQueue()
        }
    }

    fun clearError() {
        _roomError.value = null
    }

    fun clearNotice() {
        _toastNotice.value = null
    }

    fun isUserStaff(currentRoom: LiveRoom?): Boolean =
        currentRoom != null && (currentRoom.hostId == currentUserId || currentUserId in currentRoom.moderatorIds)

    fun enterRoomIfAllowed(currentRoom: LiveRoom, profile: UserProfile?, audioEngine: LiveAudioEngine) {
        if (hasJoinedRoom) return
        viewModelScope.launch {
            val banned = roomRepository.isUserBanned(roomId, currentUserId)
            if (banned) {
                _isBanned.value = true
                _roomError.value = "You are banned from this room."
                return@launch
            }
            val isStaff = isUserStaff(currentRoom)
            if (currentRoom.passwordProtected && !isStaff && !_accessGranted.value) {
                _passwordPromptNeeded.value = true
                return@launch
            }
            completeJoin(currentRoom, profile, audioEngine)
        }
    }

    fun verifyPasswordAndJoin(
        password: String,
        currentRoom: LiveRoom,
        profile: UserProfile?,
        audioEngine: LiveAudioEngine
    ) {
        val backend = VeloraBackendClient.create()
        if (backend == null) {
            _passwordError.value = "Password verification requires the deployed backend API (VELORA_BACKEND_BASE_URL)."
            return
        }
        viewModelScope.launch {
            try {
                val idToken = Firebase.auth.currentUser?.getIdToken(false)?.await()?.token
                    ?: throw IllegalStateException("Authentication expired.")
                val res = backend.verifyRoomAccess(
                    bearerToken = "Bearer $idToken",
                    body = VerifyRoomAccessRequest(roomId = roomId, password = password.trim())
                )
                if (res.allowed) {
                    lastVerifiedPassword = password.trim()
                    _passwordError.value = null
                    _passwordPromptNeeded.value = false
                    _accessGranted.value = true
                    completeJoin(currentRoom, profile, audioEngine)
                } else {
                    _passwordError.value = res.message
                }
            } catch (e: Exception) {
                _passwordError.value = e.localizedMessage ?: "Unable to verify password."
            }
        }
    }

    private suspend fun completeJoin(currentRoom: LiveRoom, profile: UserProfile?, audioEngine: LiveAudioEngine) {
        hasJoinedRoom = true
        _accessGranted.value = true
        val name = profile?.displayName ?: Firebase.auth.currentUser?.displayName ?: "Listener"
        val avatar = profile?.avatarUrl ?: Firebase.auth.currentUser?.photoUrl?.toString().orEmpty()
        val isHost = currentRoom.hostId == currentUserId
        roomRepository.joinRoom(roomId, currentRoom.hostId, name, avatar, isHost)
            .onFailure { _roomError.value = it.localizedMessage }
        connectLiveKitAudio(currentRoom, audioEngine, enableMicOnJoin = isHost)
    }

    fun connectLiveKitAudio(currentRoom: LiveRoom?, audioEngine: LiveAudioEngine, enableMicOnJoin: Boolean) {
        val targetRoom = currentRoom ?: return
        val backend = VeloraBackendClient.create()
        if (backend == null) {
            audioEngine.markLiveKitTokenRequired(
                "LiveKit SDK ready · Set VELORA_BACKEND_BASE_URL to enable multi-device WebRTC voice."
            )
            return
        }
        viewModelScope.launch {
            try {
                val idToken = Firebase.auth.currentUser?.getIdToken(false)?.await()?.token
                    ?: throw IllegalStateException("Please sign in again.")
                val tokenResp = backend.fetchLiveKitToken(
                    bearerToken = "Bearer $idToken",
                    body = LiveKitTokenRequest(
                        roomId = roomId,
                        roomName = targetRoom.liveKitRoomName.ifBlank { "velora_$roomId" },
                        password = lastVerifiedPassword
                    )
                )
                audioEngine.connectToLiveKit(
                    serverUrl = tokenResp.serverUrl,
                    token = tokenResp.token,
                    enableMicOnJoin = enableMicOnJoin && tokenResp.canPublish
                )
            } catch (e: Exception) {
                audioEngine.markLiveKitTokenRequired(
                    e.localizedMessage ?: "LiveKit token server unavailable."
                )
            }
        }
    }

    fun sendHeartbeat() {
        val r = room.value ?: return
        if (!hasJoinedRoom || r.status != "LIVE") return
        viewModelScope.launch {
            roomRepository.heartbeatRoom(roomId, isUserStaff(r))
        }
    }

    fun leaveRoom(occupiedSeatIndex: Int?, onDone: () -> Unit = {}) {
        if (!hasJoinedRoom) {
            onDone()
            return
        }
        hasJoinedRoom = false
        viewModelScope.launch {
            roomRepository.leaveRoom(roomId, occupiedSeatIndex)
            onDone()
        }
    }

    fun claimSeat(seatIndex: Int, profile: UserProfile?, isMod: Boolean = false, isHost: Boolean = false) {
        if (seatIndex in _busySeatIndices.value) return
        viewModelScope.launch {
            _busySeatIndices.value += seatIndex
            val name = profile?.displayName ?: Firebase.auth.currentUser?.displayName ?: "Speaker"
            val avatar = profile?.avatarUrl ?: Firebase.auth.currentUser?.photoUrl?.toString().orEmpty()
            val role = when {
                isHost -> "HOST"
                isMod -> "MOD"
                else -> "SPEAKER"
            }
            roomRepository.claimEmptySeat(roomId, seatIndex, name, avatar, role)
                .onFailure { _roomError.value = it.localizedMessage ?: "Could not take seat" }
            _busySeatIndices.value -= seatIndex
        }
    }

    fun leaveOrClearSeat(
        seatIndex: Int,
        actorName: String = "",
        targetUserId: String = "",
        targetUserName: String = "",
        isRemovalByStaff: Boolean = false
    ) {
        if (seatIndex in _busySeatIndices.value) return
        viewModelScope.launch {
            _busySeatIndices.value += seatIndex
            roomRepository.clearSeat(roomId, seatIndex, actorName, targetUserId, targetUserName, isRemovalByStaff)
                .onFailure { _roomError.value = it.localizedMessage ?: "Could not clear seat" }
            _busySeatIndices.value -= seatIndex
        }
    }

    fun toggleSeatLock(seatIndex: Int, locked: Boolean, actorName: String) {
        viewModelScope.launch {
            roomRepository.toggleSeatLock(roomId, seatIndex, locked, actorName)
                .onSuccess { _toastNotice.value = if (locked) "Seat #${seatIndex + 1} locked" else "Seat #${seatIndex + 1} unlocked" }
                .onFailure { _roomError.value = it.localizedMessage ?: "Could not update seat lock" }
        }
    }

    fun toggleMute(
        seatIndex: Int,
        targetMuted: Boolean,
        actorName: String = "",
        targetUserId: String = "",
        targetUserName: String = "",
        byStaff: Boolean = false
    ) {
        viewModelScope.launch {
            roomRepository.toggleSeatMute(roomId, seatIndex, targetMuted, actorName, targetUserId, targetUserName, byStaff)
                .onFailure { _roomError.value = it.localizedMessage ?: "Could not toggle mic" }
        }
    }

    fun requestMic(roomHostId: String, seatIndex: Int, profile: UserProfile?) {
        viewModelScope.launch {
            val name = profile?.displayName ?: Firebase.auth.currentUser?.displayName ?: "Listener"
            val avatar = profile?.avatarUrl ?: Firebase.auth.currentUser?.photoUrl?.toString().orEmpty()
            roomRepository.requestMicSeat(roomId, roomHostId, seatIndex, name, avatar)
                .onSuccess { _toastNotice.value = "Seat #${seatIndex + 1} request sent" }
                .onFailure { _roomError.value = it.localizedMessage ?: "Could not send mic request" }
        }
    }

    fun cancelSeatRequest(requestId: String) {
        viewModelScope.launch {
            roomRepository.cancelSeatRequest(roomId, requestId)
                .onSuccess { _toastNotice.value = "Seat request cancelled" }
                .onFailure { _roomError.value = it.localizedMessage ?: "Could not cancel request" }
        }
    }

    fun resolveRequest(req: RoomSeatRequest, approve: Boolean) {
        viewModelScope.launch {
            roomRepository.resolveSeatRequest(roomId, req, approve)
                .onSuccess {
                    _toastNotice.value = if (approve) "${req.requesterName} joined Seat #${req.seatIndex + 1}" else "Request rejected"
                }
                .onFailure { _roomError.value = it.localizedMessage ?: "Could not update request" }
        }
    }

    fun assignModerator(targetUserId: String, targetUserName: String, assign: Boolean, actorName: String, seatIndex: Int?) {
        viewModelScope.launch {
            roomRepository.assignModerator(roomId, targetUserId, targetUserName, assign, actorName, seatIndex)
                .onSuccess {
                    _toastNotice.value = if (assign) "$targetUserName is now a Moderator" else "$targetUserName removed as Moderator"
                }
                .onFailure { _roomError.value = it.localizedMessage ?: "Could not update moderator role" }
        }
    }

    fun banUser(
        roomHostId: String,
        targetUserId: String,
        targetUserName: String,
        reason: String,
        actorName: String,
        seatIndex: Int?
    ) {
        viewModelScope.launch {
            roomRepository.banUserFromRoom(roomId, roomHostId, targetUserId, targetUserName, reason, actorName, seatIndex)
                .onSuccess { _toastNotice.value = "$targetUserName banned from room" }
                .onFailure { _roomError.value = it.localizedMessage ?: "Ban failed" }
        }
    }

    fun unbanUser(targetUserId: String, targetUserName: String, actorName: String) {
        viewModelScope.launch {
            roomRepository.unbanUserFromRoom(roomId, targetUserId, targetUserName, actorName)
                .onSuccess { _toastNotice.value = "Unbanned $targetUserName" }
                .onFailure { _roomError.value = it.localizedMessage ?: "Unban failed" }
        }
    }

    fun sendMessage(text: String, profile: UserProfile?) {
        viewModelScope.launch {
            val name = profile?.displayName ?: Firebase.auth.currentUser?.displayName ?: "Member"
            val avatar = profile?.avatarUrl ?: Firebase.auth.currentUser?.photoUrl?.toString().orEmpty()
            roomRepository.sendRoomMessage(roomId, name, avatar, text)
                .onFailure { _roomError.value = it.localizedMessage ?: "Failed to send message" }
        }
    }

    fun sendGift(gift: GiftCatalogItem, recipientId: String, recipientName: String, quantity: Int) {
        if (_sendingGift.value) return
        val backend = VeloraBackendClient.create()
        if (backend == null) {
            _roomError.value = "Sending gifts requires the trusted backend (VELORA_BACKEND_BASE_URL) so coins are deducted atomically server-side."
            return
        }
        viewModelScope.launch {
            _sendingGift.value = true
            try {
                val idToken = Firebase.auth.currentUser?.getIdToken(false)?.await()?.token
                    ?: throw IllegalStateException("Authentication required.")
                val res = backend.sendGift(
                    bearerToken = "Bearer $idToken",
                    body = SendGiftRequest(
                        roomId = roomId,
                        giftId = gift.id,
                        recipientId = recipientId,
                        quantity = quantity.coerceIn(1, 99),
                        idempotencyKey = UUID.randomUUID().toString()
                    )
                )
                if (res.success) {
                    _toastNotice.value = "Sent ${quantity}× ${gift.name} to $recipientName"
                } else {
                    _roomError.value = res.message
                }
            } catch (e: Exception) {
                _roomError.value = e.localizedMessage ?: "Gift sending failed."
            } finally {
                _sendingGift.value = false
            }
        }
    }

    fun updateAnnouncement(text: String, actorName: String) {
        viewModelScope.launch {
            roomRepository.updateAnnouncement(roomId, text, actorName)
                .onSuccess { _toastNotice.value = "Announcement updated" }
                .onFailure { _roomError.value = it.localizedMessage ?: "Failed to update announcement" }
        }
    }

    fun closeRoom(actorName: String, onClosed: () -> Unit) {
        hasJoinedRoom = false
        viewModelScope.launch {
            roomRepository.closeRoom(roomId, actorName)
                .onSuccess { onClosed() }
                .onFailure { _roomError.value = it.localizedMessage ?: "Failed to close room" }
        }
    }
}
