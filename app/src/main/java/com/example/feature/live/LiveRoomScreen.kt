package com.example.feature.live

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.audio.LiveAudioEngine
import com.example.core.audio.VoiceTransportState
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.LiveBadge
import com.example.core.designsystem.roomCoverDrawableRes
import com.example.data.models.BlockedUser
import com.example.data.models.GiftCatalogItem
import com.example.data.models.RoomMessage
import com.example.data.models.RoomSeat
import com.example.data.models.UserProfile
import com.example.data.models.Wallet
import com.example.ui.theme.VeloraAqua
import com.example.ui.theme.VeloraCrimson
import com.example.ui.theme.VeloraEmerald
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraObsidian
import com.example.ui.theme.VeloraRose
import kotlinx.coroutines.delay

private val QUICK_EMOJIS = listOf("👏", "🔥", "❤️", "👑", "✨", "🎉", "🎶", "😍")

@Composable
fun LiveRoomScreen(
    viewModel: LiveRoomViewModel,
    currentProfile: UserProfile?,
    gifts: List<GiftCatalogItem>,
    wallet: Wallet?,
    blockedUsers: List<BlockedUser>,
    onBack: () -> Unit,
    onOpenGifts: () -> Unit,
    onOpenWallet: () -> Unit = {},
    soundEffects: Boolean = true,
    onReportRoom: (String) -> Unit,
    onReportMessage: (String) -> Unit = {},
    onBlockUser: (String, String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val room by viewModel.room.collectAsStateWithLifecycle()
    val participants by viewModel.participants.collectAsStateWithLifecycle()
    val seats by viewModel.seats.collectAsStateWithLifecycle()
    val seatRequests by viewModel.seatRequests.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val bans by viewModel.bans.collectAsStateWithLifecycle()
    val modLogs by viewModel.moderationActions.collectAsStateWithLifecycle()
    val busySeatIndices by viewModel.busySeatIndices.collectAsStateWithLifecycle()
    val roomError by viewModel.roomError.collectAsStateWithLifecycle()
    val toastNotice by viewModel.toastNotice.collectAsStateWithLifecycle()
    val isBanned by viewModel.isBanned.collectAsStateWithLifecycle()
    val passwordNeeded by viewModel.passwordPromptNeeded.collectAsStateWithLifecycle()
    val passwordError by viewModel.passwordError.collectAsStateWithLifecycle()
    val activeGiftEvent by viewModel.activeGiftEvent.collectAsStateWithLifecycle()
    val sendingGift by viewModel.sendingGift.collectAsStateWithLifecycle()

    val audioEngine = remember(context) { LiveAudioEngine(context.applicationContext) }
    val micLevel by audioEngine.micLevel.collectAsStateWithLifecycle()
    val outputRoute by audioEngine.outputRoute.collectAsStateWithLifecycle()
    val transportState by audioEngine.transportState.collectAsStateWithLifecycle()
    val transportMessage by audioEngine.transportMessage.collectAsStateWithLifecycle()
    val activeSpeakerIds by audioEngine.activeSpeakerIds.collectAsStateWithLifecycle()
    val isLiveKitConnected by audioEngine.isLiveKitConnected.collectAsStateWithLifecycle()

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasMicPermission = granted
    }

    val mySeat = seats.firstOrNull { it.occupied && it.userId == viewModel.currentUserId }
    val latestOccupiedSeatIndex by rememberUpdatedState(mySeat?.seatIndex?.toInt())
    val myPendingRequest = seatRequests.firstOrNull { it.requesterId == viewModel.currentUserId }
    val isHost = room?.hostId == viewModel.currentUserId
    val isMod = room?.moderatorIds?.contains(viewModel.currentUserId) == true
    val isStaff = isHost || isMod
    val actorName = currentProfile?.displayName ?: "Member"
    val blockedIds = remember(blockedUsers) { blockedUsers.map { it.blockedUserId }.toSet() }
    val visibleMessages = remember(messages, blockedIds) {
        messages.filter { it.messageType != "CHAT" || it.senderId !in blockedIds }
    }

    val exitCleanly = {
        viewModel.leaveRoom(latestOccupiedSeatIndex) {
            audioEngine.release()
            onBack()
        }
    }

    BackHandler { exitCleanly() }

    // Enter room once metadata loads & verify ban / private password gate
    LaunchedEffect(room?.id, room?.status) {
        val currentRoom = room ?: return@LaunchedEffect
        if (currentRoom.status == "CLOSED") {
            audioEngine.release()
            onBack()
            return@LaunchedEffect
        }
        viewModel.enterRoomIfAllowed(currentRoom, currentProfile, audioEngine)
    }

    // Periodic presence heartbeat for lifecycle & abandoned-room cleanup
    LaunchedEffect(room?.id) {
        while (true) {
            delay(60_000L)
            viewModel.sendHeartbeat()
        }
    }

    val shouldPublishMic = hasMicPermission && mySeat != null && !mySeat.muted
    LaunchedEffect(shouldPublishMic, isLiveKitConnected) {
        audioEngine.setLiveKitMicrophoneEnabled(shouldPublishMic)
        audioEngine.monitorLocalMicrophone(shouldPublishMic && !isLiveKitConnected)
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.leaveRoom(latestOccupiedSeatIndex)
            audioEngine.release()
        }
    }

    val chatListState = rememberLazyListState()
    LaunchedEffect(visibleMessages.size) {
        if (visibleMessages.isNotEmpty()) {
            chatListState.animateScrollToItem(visibleMessages.lastIndex)
        }
    }

    var chatInput by remember { mutableStateOf("") }
    var showAnnouncementDialog by remember { mutableStateOf(false) }
    var announcementDraft by remember { mutableStateOf("") }
    var showSeatDialog by remember { mutableStateOf<RoomSeat?>(null) }
    var showGiftSheet by remember { mutableStateOf(false) }
    var showHostSheet by remember { mutableStateOf(false) }
    var showAudioDialog by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var selectedChatMsg by remember { mutableStateOf<RoomMessage?>(null) }

    val roomCodeLabel = room?.roomCode?.ifBlank { room?.id?.take(6)?.uppercase().orEmpty() }.orEmpty()

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(roomCoverDrawableRes(room?.coverKey ?: "lounge")),
            contentDescription = stringResource(R.string.cd_room_cover),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            VeloraObsidian.copy(alpha = 0.88f),
                            VeloraObsidian.copy(alpha = 0.80f),
                            VeloraObsidian.copy(alpha = 0.96f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Luxury Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(onClick = exitCleanly, modifier = Modifier.testTag("room_exit_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.live_leave_room), tint = Color.White)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            LiveBadge()
                            Text(
                                text = room?.title ?: "Live Stage",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.clickable {
                                if (roomCodeLabel.isNotBlank()) copyRoomCode(context, roomCodeLabel)
                            }
                        ) {
                            Text(
                                text = "Host: ${room?.hostName ?: "…"} · $roomCodeLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = VeloraGold,
                                maxLines = 1
                            )
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy room ID", tint = VeloraGold, modifier = Modifier.size(11.dp))
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.1f))
                            .clickable(enabled = isStaff) { showHostSheet = true }
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Group, contentDescription = null, tint = VeloraGold, modifier = Modifier.size(14.dp))
                        Text((room?.participantCount ?: participants.size.toLong().coerceAtLeast(1L)).toString(), style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                    IconButton(onClick = { showShareDialog = true }, modifier = Modifier.testTag("room_share_button")) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share room", tint = Color.White)
                    }
                    Box {
                        IconButton(onClick = { showMoreMenu = true }, modifier = Modifier.testTag("room_more_button")) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "More options", tint = Color.White)
                        }
                        DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                            if (isStaff) {
                                DropdownMenuItem(
                                    text = { Text(if (isHost) "Host Control Panel" else "Moderator Panel") },
                                    onClick = {
                                        showMoreMenu = false
                                        showHostSheet = true
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Audio Settings") },
                                onClick = {
                                    showMoreMenu = false
                                    showAudioDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_report)) },
                                leadingIcon = { Icon(Icons.Rounded.Flag, contentDescription = null) },
                                onClick = {
                                    showMoreMenu = false
                                    room?.id?.let(onReportRoom)
                                }
                            )
                            if (isHost) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.live_close_room), color = VeloraCrimson) },
                                    leadingIcon = { Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, tint = VeloraCrimson) },
                                    onClick = {
                                        showMoreMenu = false
                                        viewModel.closeRoom(actorName) {
                                            audioEngine.release()
                                            onBack()
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Announcement + LiveKit transport status strip
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                onClick = if (isStaff) {
                    {
                        announcementDraft = room?.announcement.orEmpty()
                        showAnnouncementDialog = true
                    }
                } else null
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Campaign, contentDescription = null, tint = VeloraGold, modifier = Modifier.size(16.dp))
                        Text(
                            text = room?.announcement?.ifBlank { "Welcome! Tap an open seat or request the mic." } ?: "Loading stage…",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val statusColor = when (transportState) {
                            VoiceTransportState.CONNECTED -> VeloraEmerald
                            VoiceTransportState.RECONNECTING, VoiceTransportState.CONNECTING -> VeloraGold
                            VoiceTransportState.ERROR -> VeloraCrimson
                            else -> VeloraAqua
                        }
                        Text(
                            text = transportMessage ?: stringResource(R.string.live_kit_notice),
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor.copy(alpha = 0.9f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Audio",
                            style = MaterialTheme.typography.labelSmall,
                            color = VeloraGold,
                            modifier = Modifier.clickable { showAudioDialog = true }.padding(start = 8.dp)
                        )
                    }
                }
            }

            // Status notices & errors
            toastNotice?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelSmall,
                    color = VeloraEmerald,
                    modifier = Modifier.clickable { viewModel.clearNotice() }
                )
            }
            roomError?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelSmall,
                    color = VeloraCrimson,
                    modifier = Modifier.clickable { viewModel.clearError() }
                )
            }

            // Microphone permission banner
            if (!hasMicPermission && !isBanned) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    goldBorder = true,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    onClick = { micPermLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.live_mic_permission_needed), style = MaterialTheme.typography.bodySmall, color = Color.White, modifier = Modifier.weight(1f))
                        Text(stringResource(R.string.live_mic_grant), style = MaterialTheme.typography.labelMedium, color = VeloraGold)
                    }
                }
            }

            // Staff pending mic requests peek
            if (isStaff && seatRequests.isNotEmpty()) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    onClick = { showHostSheet = true }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val req = seatRequests.first()
                        Text(
                            "${req.requesterName} → Seat #${req.seatIndex + 1} (${seatRequests.size} pending)",
                            style = MaterialTheme.typography.labelMedium,
                            color = VeloraGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Row {
                            IconButton(onClick = { viewModel.resolveRequest(req, true) }) {
                                Icon(Icons.Rounded.Check, contentDescription = stringResource(R.string.action_approve), tint = VeloraEmerald)
                            }
                            IconButton(onClick = { viewModel.resolveRequest(req, false) }) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_reject), tint = VeloraCrimson)
                            }
                        }
                    }
                }
            }

            // Configurable 8-seat or 16-seat grid
            val gridHeight = if ((room?.seatCount ?: 8L) >= 16L) 288.dp else 178.dp
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(gridHeight),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(seats, key = { it.seatIndex }) { seat ->
                    val isMe = seat.occupied && seat.userId == viewModel.currentUserId
                    val speakingLiveKit = seat.occupied && seat.userId in activeSpeakerIds
                    val activeSpeaking = speakingLiveKit || (isMe && !seat.muted && micLevel > 0.08f)
                    val hasMyReqOnSeat = myPendingRequest?.seatIndex == seat.seatIndex
                    MicSeatTile(
                        seat = seat,
                        isSpeaking = activeSpeaking,
                        isBusy = seat.seatIndex.toInt() in busySeatIndices,
                        hasPendingRequest = hasMyReqOnSeat,
                        onClick = {
                            when {
                                seat.occupied -> showSeatDialog = seat
                                isStaff -> showSeatDialog = seat // Allows locking/unlocking or sitting
                                seat.locked -> Unit
                                hasMyReqOnSeat -> viewModel.cancelSeatRequest(myPendingRequest!!.id)
                                mySeat == null -> {
                                    if (isHost || isMod) {
                                        viewModel.claimSeat(seat.seatIndex.toInt(), currentProfile, isMod = isMod, isHost = isHost)
                                    } else {
                                        room?.hostId?.let { hostId ->
                                            viewModel.requestMic(hostId, seat.seatIndex.toInt(), currentProfile)
                                        }
                                    }
                                }
                            }
                        }
                    )
                }
            }

            // Real-time room chat stream
            LazyColumn(
                state = chatListState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(visibleMessages, key = { it.id }) { msg ->
                    LiveRoomChatBubble(
                        msg = msg,
                        onReportMessage = if (msg.messageType == "CHAT" && msg.senderId != viewModel.currentUserId) {
                            { selectedChatMsg = msg }
                        } else null
                    )
                }
            }

            // Quick emoji strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                QUICK_EMOJIS.forEach { emoji ->
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.09f))
                            .clickable {
                                if (chatInput.length + emoji.length <= 300) {
                                    chatInput += emoji
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(emoji)
                    }
                }
            }

            // Bottom Control Bar: Chat + Mic + Seat Request/Cancel + Speaker + Gifts
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = chatInput,
                    onValueChange = { if (it.length <= 300) chatInput = it },
                    placeholder = { Text(stringResource(R.string.live_chat_placeholder), maxLines = 1) },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("room_chat_input"),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                if (chatInput.isNotBlank()) {
                                    viewModel.sendMessage(chatInput, currentProfile)
                                    chatInput = ""
                                }
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = stringResource(R.string.action_send), tint = VeloraGold)
                        }
                    }
                )
                IconButton(
                    onClick = {
                        when {
                            mySeat != null -> {
                                if (!hasMicPermission) {
                                    micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                } else {
                                    viewModel.toggleMute(mySeat.seatIndex.toInt(), !mySeat.muted)
                                }
                            }
                            myPendingRequest != null -> {
                                viewModel.cancelSeatRequest(myPendingRequest.id)
                            }
                            else -> {
                                val openSeat = seats.firstOrNull { !it.occupied && !it.locked }
                                if (openSeat != null) {
                                    if (isStaff) {
                                        viewModel.claimSeat(openSeat.seatIndex.toInt(), currentProfile, isMod = isMod, isHost = isHost)
                                    } else {
                                        room?.hostId?.let { hostId ->
                                            viewModel.requestMic(hostId, openSeat.seatIndex.toInt(), currentProfile)
                                        }
                                    }
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                mySeat != null && !mySeat.muted -> VeloraEmerald.copy(alpha = 0.28f)
                                myPendingRequest != null -> VeloraRose.copy(alpha = 0.30f)
                                else -> Color.White.copy(alpha = 0.12f)
                            }
                        )
                        .testTag("room_mic_button")
                ) {
                    Icon(
                        imageVector = if (mySeat != null && !mySeat.muted) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                        contentDescription = if (mySeat != null) stringResource(R.string.action_mute) else stringResource(R.string.live_request_mic),
                        tint = when {
                            mySeat != null && !mySeat.muted -> VeloraEmerald
                            myPendingRequest != null -> VeloraRose
                            else -> Color.White
                        }
                    )
                }
                IconButton(
                    onClick = { showAudioDialog = true },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .testTag("room_audio_button")
                ) {
                    Icon(
                        Icons.Rounded.VolumeUp,
                        contentDescription = "Audio settings",
                        tint = if (outputRoute.name == "SPEAKER") VeloraAqua else Color.White.copy(alpha = 0.65f)
                    )
                }
                IconButton(
                    onClick = { showGiftSheet = true },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(VeloraGold, VeloraRose)))
                        .testTag("room_gift_button")
                ) {
                    Icon(Icons.Rounded.CardGiftcard, contentDescription = stringResource(R.string.profile_gifts), tint = VeloraObsidian)
                }
            }
        }

        // Non-blocking 3-tier gift animation overlay (never intercepts touches or audio focus)
        GiftAnimationEngineOverlay(
            giftMessage = activeGiftEvent,
            soundEffectsEnabled = soundEffects
        )
    }

    // Seat management dialog (occupied speaker OR empty seat locking by staff)
    showSeatDialog?.let { seat ->
        val isMine = seat.occupied && seat.userId == viewModel.currentUserId
        val isTargetHost = seat.occupied && seat.userId == room?.hostId
        val isTargetMod = seat.occupied && room?.moderatorIds?.contains(seat.userId) == true
        AlertDialog(
            onDismissRequest = { showSeatDialog = null },
            title = {
                Text(
                    if (seat.occupied) "Seat #${seat.seatIndex + 1} · ${seat.username}"
                    else "Seat #${seat.seatIndex + 1} (${if (seat.locked) "Locked" else "Open"})"
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (seat.occupied) {
                        Text("Role: ${seat.seatRole} · Mic: ${if (seat.muted) "Muted" else "Live"}")
                        if (isHost && !isMine && !isTargetHost) {
                            TextButton(onClick = {
                                viewModel.assignModerator(seat.userId, seat.username, !isTargetMod, actorName, seat.seatIndex.toInt())
                                showSeatDialog = null
                            }) {
                                Text(if (isTargetMod) "Remove Moderator" else "Assign Moderator", color = VeloraAqua)
                            }
                        }
                        if (isStaff && !isMine && !isTargetHost) {
                            TextButton(onClick = {
                                room?.hostId?.let { hostId ->
                                    viewModel.banUser(hostId, seat.userId, seat.username, "Removed by room staff", actorName, seat.seatIndex.toInt())
                                }
                                showSeatDialog = null
                            }) {
                                Text("Ban from Room", color = VeloraCrimson)
                            }
                        }
                    } else if (isStaff) {
                        if (mySeat == null && !seat.locked) {
                            TextButton(onClick = {
                                viewModel.claimSeat(seat.seatIndex.toInt(), currentProfile, isMod = isMod, isHost = isHost)
                                showSeatDialog = null
                            }) { Text("Take This Seat", color = VeloraGold) }
                        }
                        TextButton(onClick = {
                            viewModel.toggleSeatLock(seat.seatIndex.toInt(), !seat.locked, actorName)
                            showSeatDialog = null
                        }) {
                            Icon(if (seat.locked) Icons.Rounded.LockOpen else Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(if (seat.locked) " Unlock Seat" else " Lock Seat")
                        }
                    }
                }
            },
            confirmButton = {
                if (seat.occupied && (isStaff || isMine)) {
                    TextButton(onClick = {
                        viewModel.toggleMute(
                            seatIndex = seat.seatIndex.toInt(),
                            targetMuted = !seat.muted,
                            actorName = actorName,
                            targetUserId = seat.userId,
                            targetUserName = seat.username,
                            byStaff = isStaff && !isMine
                        )
                        showSeatDialog = null
                    }) {
                        Text(if (seat.muted) stringResource(R.string.action_unmute) else stringResource(R.string.action_mute))
                    }
                }
            },
            dismissButton = {
                if (seat.occupied && (isStaff || isMine)) {
                    TextButton(onClick = {
                        viewModel.leaveOrClearSeat(
                            seatIndex = seat.seatIndex.toInt(),
                            actorName = actorName,
                            targetUserId = seat.userId,
                            targetUserName = seat.username,
                            isRemovalByStaff = isStaff && !isMine
                        )
                        showSeatDialog = null
                    }) {
                        Text(if (isMine) "Step Down" else "Remove Speaker", color = VeloraCrimson)
                    }
                } else {
                    TextButton(onClick = { showSeatDialog = null }) {
                        Text(stringResource(R.string.action_close))
                    }
                }
            }
        )
    }

    selectedChatMsg?.let { msg ->
        AlertDialog(
            onDismissRequest = { selectedChatMsg = null },
            title = { Text(msg.senderName) },
            text = { Text("\"${msg.text}\"") },
            confirmButton = {
                TextButton(onClick = {
                    onReportMessage(msg.id)
                    selectedChatMsg = null
                }) { Text("Report Message", color = VeloraGold) }
            },
            dismissButton = {
                TextButton(onClick = {
                    onBlockUser(msg.senderId, msg.senderName)
                    selectedChatMsg = null
                }) { Text("Block User", color = VeloraCrimson) }
            }
        )
    }

    if (showGiftSheet) {
        GiftStoreBottomSheet(
            gifts = gifts,
            wallet = wallet,
            room = room,
            seats = seats,
            currentUserId = viewModel.currentUserId,
            sendingGift = sendingGift,
            onDismiss = { showGiftSheet = false },
            onOpenFullCatalog = onOpenGifts,
            onOpenWallet = onOpenWallet,
            onSendGift = { gift, recId, recName, qty ->
                viewModel.sendGift(gift, recId, recName, qty)
            }
        )
    }

    if (showHostSheet) {
        HostControlBottomSheet(
            room = room,
            isHost = isHost,
            participants = participants,
            seats = seats,
            seatRequests = seatRequests,
            bans = bans,
            logs = modLogs,
            currentUserId = viewModel.currentUserId,
            onDismiss = { showHostSheet = false },
            onEditAnnouncement = {
                announcementDraft = room?.announcement.orEmpty()
                showAnnouncementDialog = true
            },
            onApproveRequest = { req, approve -> viewModel.resolveRequest(req, approve) },
            onToggleMod = { p, assign, seatIdx ->
                viewModel.assignModerator(p.userId, p.displayName, assign, actorName, seatIdx)
            },
            onBanParticipant = { p, seatIdx ->
                room?.hostId?.let { hostId ->
                    viewModel.banUser(hostId, p.userId, p.displayName, "Banned by room staff", actorName, seatIdx)
                }
            },
            onUnban = { ban -> viewModel.unbanUser(ban.bannedUserId, ban.bannedUserName, actorName) },
            onCloseRoom = {
                viewModel.closeRoom(actorName) {
                    audioEngine.release()
                    onBack()
                }
            }
        )
    }

    if (showAudioDialog) {
        AudioSettingsDialog(
            outputRoute = outputRoute,
            transportState = transportState,
            transportMessage = transportMessage,
            hasMicPermission = hasMicPermission,
            onSelectRoute = { audioEngine.setAudioOutputRoute(it) },
            onRequestMicPermission = { micPermLauncher.launch(Manifest.permission.RECORD_AUDIO) },
            onReconnect = { viewModel.connectLiveKitAudio(room, audioEngine, enableMicOnJoin = shouldPublishMic) },
            onDismiss = { showAudioDialog = false }
        )
    }

    if (showShareDialog && room != null) {
        ShareRoomDialog(
            room = room!!,
            context = context,
            onCopied = { viewModel.clearError() },
            onDismiss = { showShareDialog = false }
        )
    }

    if (passwordNeeded && room != null) {
        PrivatePasswordDialog(
            errorText = passwordError,
            onSubmit = { pwd -> viewModel.verifyPasswordAndJoin(pwd, room!!, currentProfile, audioEngine) },
            onCancel = exitCleanly
        )
    }

    if (isBanned) {
        AlertDialog(
            onDismissRequest = onBack,
            title = { Text("Access Restricted") },
            text = { Text("You are banned from participating in this live voice room.") },
            confirmButton = { TextButton(onClick = onBack) { Text("Leave") } }
        )
    }

    if (showAnnouncementDialog) {
        AlertDialog(
            onDismissRequest = { showAnnouncementDialog = false },
            title = { Text("Update Announcement") },
            text = {
                OutlinedTextField(
                    value = announcementDraft,
                    onValueChange = { if (it.length <= 240) announcementDraft = it },
                    label = { Text("Announcement") },
                    maxLines = 3
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updateAnnouncement(announcementDraft, actorName)
                    showAnnouncementDialog = false
                }) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showAnnouncementDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
