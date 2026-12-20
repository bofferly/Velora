package com.example.feature.live

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.audio.AudioOutputRoute
import com.example.core.audio.VoiceTransportState
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.RolePillBadge
import com.example.core.designsystem.VeloraAvatar
import com.example.core.designsystem.VeloraGradientButton
import com.example.core.network.VeloraBackendClient
import com.example.data.models.GiftCatalogItem
import com.example.data.models.LiveRoom
import com.example.data.models.RoomBan
import com.example.data.models.RoomMessage
import com.example.data.models.RoomModerationAction
import com.example.data.models.RoomParticipant
import com.example.data.models.RoomSeat
import com.example.data.models.RoomSeatRequest
import com.example.data.models.Wallet
import com.example.ui.theme.VeloraAqua
import com.example.ui.theme.VeloraCrimson
import com.example.ui.theme.VeloraEmerald
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraGoldSoft
import com.example.ui.theme.VeloraMidnight
import com.example.ui.theme.VeloraObsidian
import com.example.ui.theme.VeloraRose
import com.example.ui.theme.VeloraViolet
import java.text.SimpleDateFormat
import java.util.Locale

internal fun formatRoomTime(msg: RoomMessage): String {
    val date = msg.createdAt?.toDate() ?: return ""
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)
}

internal fun copyRoomCode(context: Context, value: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText("Velora Room ID", value))
}

internal fun shareRoomLink(context: Context, room: LiveRoom) {
    val code = room.roomCode.ifBlank { room.id }
    val shareText = "Join \"${room.title}\" live on Velora!\nRoom ID: $code\nLink: velora://room/${room.id}"
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Join ${room.title} on Velora")
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    context.startActivity(Intent.createChooser(intent, "Share Velora Room"))
}

@Composable
internal fun MicSeatTile(
    seat: RoomSeat,
    isSpeaking: Boolean,
    isBusy: Boolean,
    hasPendingRequest: Boolean,
    onClick: () -> Unit
) {
    val ringColor by animateColorAsState(
        targetValue = when {
            seat.locked && !seat.occupied -> VeloraCrimson.copy(alpha = 0.65f)
            isSpeaking -> VeloraEmerald
            seat.seatRole == "HOST" -> VeloraGold
            seat.seatRole == "MOD" -> VeloraAqua
            seat.occupied -> VeloraViolet
            hasPendingRequest -> VeloraRose
            else -> Color.White.copy(alpha = 0.25f)
        },
        label = "seat_ring"
    )

    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = !isBusy, onClick = onClick)
            .testTag("seat_tile_${seat.seatIndex}")
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            when {
                isBusy -> {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.1f))
                            .border(1.dp, VeloraGold, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = VeloraGold, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    }
                }
                seat.occupied -> {
                    VeloraAvatar(
                        imageUrl = seat.avatarUrl,
                        displayName = seat.username,
                        size = 52.dp,
                        ringColors = listOf(ringColor, if (isSpeaking) VeloraAqua else VeloraRose),
                        speaking = isSpeaking
                    )
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(VeloraObsidian)
                            .border(1.dp, ringColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (seat.muted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                            contentDescription = null,
                            tint = if (seat.muted) VeloraCrimson else VeloraEmerald,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                    if (seat.seatRole == "HOST" || seat.seatRole == "MOD") {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .clip(RoundedCornerShape(50))
                                .background(if (seat.seatRole == "HOST") VeloraGold else VeloraAqua)
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = seat.seatRole,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = VeloraObsidian
                            )
                        }
                    }
                }
                seat.locked -> {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(VeloraCrimson.copy(alpha = 0.12f))
                            .border(1.dp, VeloraCrimson.copy(alpha = 0.55f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Seat locked",
                            tint = VeloraCrimson,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(if (hasPendingRequest) VeloraRose.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.08f))
                            .border(1.dp, ringColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (hasPendingRequest) Icons.Rounded.Mic else Icons.Rounded.Add,
                            contentDescription = if (hasPendingRequest) "Request pending" else "Join seat",
                            tint = if (hasPendingRequest) VeloraRose else Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
        Text(
            text = when {
                seat.occupied -> seat.username
                seat.locked -> "Locked"
                hasPendingRequest -> "Requested"
                else -> "#${seat.seatIndex + 1}"
            },
            style = MaterialTheme.typography.labelSmall,
            color = when {
                seat.occupied -> Color.White
                seat.locked -> VeloraCrimson
                hasPendingRequest -> VeloraRose
                else -> Color.White.copy(alpha = 0.62f)
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun GiftAnimationOverlay(
    giftMessage: RoomMessage?,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = giftMessage != null,
        enter = fadeIn() + slideInVertically { -it / 2 },
        exit = fadeOut() + slideOutVertically { -it / 2 },
        modifier = modifier
    ) {
        giftMessage?.let { msg ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            listOf(VeloraGold.copy(alpha = 0.92f), VeloraRose.copy(alpha = 0.92f))
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CardGiftcard,
                    contentDescription = null,
                    tint = VeloraObsidian,
                    modifier = Modifier.size(24.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${msg.senderName} → ${msg.recipientName.ifBlank { "Stage" }}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = VeloraObsidian,
                        maxLines = 1
                    )
                    Text(
                        text = msg.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = VeloraObsidian.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
internal fun LiveRoomChatBubble(
    msg: RoomMessage,
    onReportMessage: (() -> Unit)?
) {
    val bgColor = when (msg.messageType) {
        "GIFT" -> Brush.horizontalGradient(listOf(VeloraGold.copy(alpha = 0.25f), VeloraRose.copy(alpha = 0.22f)))
        "SYSTEM" -> Brush.horizontalGradient(listOf(VeloraAqua.copy(alpha = 0.16f), VeloraViolet.copy(alpha = 0.16f)))
        else -> Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.45f), Color.Black.copy(alpha = 0.35f)))
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(
                width = 1.dp,
                color = when (msg.messageType) {
                    "GIFT" -> VeloraGold.copy(alpha = 0.5f)
                    "SYSTEM" -> VeloraAqua.copy(alpha = 0.35f)
                    else -> Color.White.copy(alpha = 0.08f)
                },
                shape = RoundedCornerShape(14.dp)
            )
            .then(if (onReportMessage != null) Modifier.clickable(onClick = onReportMessage) else Modifier)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (msg.messageType == "CHAT") {
            VeloraAvatar(msg.senderAvatarUrl, msg.senderName, size = 24.dp, ringColors = listOf(VeloraGold, VeloraViolet))
        } else if (msg.messageType == "GIFT") {
            Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = VeloraGold, modifier = Modifier.size(18.dp))
        }
        Column {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = msg.senderName,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (msg.messageType == "SYSTEM") VeloraAqua else VeloraGold
                )
                val ts = formatRoomTime(msg)
                if (ts.isNotBlank()) {
                    Text(ts, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.5f))
                }
            }
            Text(
                text = msg.text,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GiftStoreBottomSheet(
    gifts: List<GiftCatalogItem>,
    wallet: Wallet?,
    room: LiveRoom?,
    seats: List<RoomSeat>,
    currentUserId: String,
    sendingGift: Boolean = false,
    onDismiss: () -> Unit,
    onOpenFullCatalog: () -> Unit,
    onOpenWallet: () -> Unit = {},
    onSendGift: (gift: GiftCatalogItem, recipientId: String, recipientName: String, quantity: Int) -> Unit
) {
    val recipients = remember(room, seats, currentUserId) {
        val list = mutableListOf<Pair<String, String>>()
        room?.let {
            if (it.hostId != currentUserId) list.add(it.hostId to "${it.hostName} (Host)")
        }
        seats.filter { it.occupied && it.userId != currentUserId && it.userId != room?.hostId }
            .forEach { list.add(it.userId to it.username) }
        list
    }
    val categories = remember { listOf("All") + com.example.core.common.VeloraConstants.GIFT_CATEGORIES }
    var selectedCategory by remember { mutableStateOf("All") }
    val filteredGifts = remember(gifts, selectedCategory) {
        if (selectedCategory == "All") gifts
        else gifts.filter { it.category.equals(selectedCategory, ignoreCase = true) }
    }
    var selectedRecipient by remember(recipients) { mutableStateOf(recipients.firstOrNull()) }
    var selectedGift by remember(filteredGifts) { mutableStateOf(filteredGifts.firstOrNull() ?: gifts.firstOrNull()) }
    var quantity by remember { mutableIntStateOf(1) }
    val backendConfigured = VeloraBackendClient.isConfigured()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = VeloraMidnight
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Send Virtual Gift", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(VeloraGold.copy(alpha = 0.16f))
                        .clickable {
                            onDismiss()
                            onOpenWallet()
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = VeloraGold, modifier = Modifier.size(16.dp))
                    Text("%,d".format(wallet?.coinBalance ?: 0L), style = MaterialTheme.typography.labelLarge, color = VeloraGoldSoft)
                    Text("+ ", style = MaterialTheme.typography.labelLarge, color = VeloraGold)
                }
            }

            if (!backendConfigured) {
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(10.dp)) {
                    Text(
                        text = stringResource(R.string.gift_server_guard),
                        style = MaterialTheme.typography.bodySmall,
                        color = VeloraAqua
                    )
                }
            }

            if (recipients.isNotEmpty()) {
                Text("Recipient", style = MaterialTheme.typography.labelMedium, color = VeloraGold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    recipients.forEach { pair ->
                        FilterChip(
                            selected = selectedRecipient?.first == pair.first,
                            onClick = { selectedRecipient = pair },
                            label = { Text(pair.second) }
                        )
                    }
                }
            } else {
                Text("No other speakers on stage yet to receive gifts.", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categories.forEach { cat ->
                    FilterChip(selected = selectedCategory == cat, onClick = { selectedCategory = cat }, label = { Text(cat) })
                }
            }

            if (filteredGifts.isEmpty()) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("No active gifts in $selectedCategory.", style = MaterialTheme.typography.titleSmall, color = Color.White)
                        TextButton(onClick = {
                            onDismiss()
                            onOpenFullCatalog()
                        }) { Text("Open Gift Store") }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    filteredGifts.forEach { gift ->
                        val selected = selectedGift?.id == gift.id
                        val tierTint = when (gift.animationTier.uppercase()) {
                            "LUXURY" -> VeloraGold
                            "PREMIUM" -> VeloraRose
                            else -> VeloraAqua
                        }
                        GlassCard(
                            goldBorder = selected,
                            onClick = { selectedGift = gift },
                            contentPadding = PaddingValues(10.dp),
                            modifier = Modifier.width(114.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.CardGiftcard, contentDescription = gift.name, tint = tierTint, modifier = Modifier.size(28.dp))
                                Text(gift.name, style = MaterialTheme.typography.labelMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                RolePillBadge(gift.animationTier.ifBlank { "BASIC" }, accent = tierTint)
                                Text("%,d coins".format(gift.coinPrice), style = MaterialTheme.typography.labelSmall, color = VeloraGold)
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Qty:", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.8f))
                    listOf(1, 5, 10, 25).forEach { q ->
                        FilterChip(selected = quantity == q, onClick = { quantity = q }, label = { Text("${q}×") })
                    }
                }
                val gift = selectedGift
                val rec = selectedRecipient
                val totalCost = (gift?.coinPrice ?: 0L) * quantity
                val balance = wallet?.coinBalance ?: 0L
                val insufficient = gift != null && balance < totalCost
                if (insufficient) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Insufficient balance (need %,d coins)".format(totalCost), style = MaterialTheme.typography.labelSmall, color = VeloraCrimson)
                        TextButton(onClick = { onDismiss(); onOpenWallet() }) { Text("Recharge", color = VeloraGold) }
                    }
                }
                val canSend = backendConfigured && !sendingGift && gift != null && rec != null && !insufficient
                VeloraGradientButton(
                    text = if (gift != null) "Send ${quantity}× ${gift.name} (%,d)".format(totalCost) else "Select Gift",
                    icon = Icons.Rounded.CardGiftcard,
                    enabled = canSend,
                    onClick = {
                        if (gift != null && rec != null) {
                            onSendGift(gift, rec.first, rec.second, quantity)
                            onDismiss()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HostControlBottomSheet(
    room: LiveRoom?,
    isHost: Boolean,
    participants: List<RoomParticipant>,
    seats: List<RoomSeat>,
    seatRequests: List<RoomSeatRequest>,
    bans: List<RoomBan>,
    logs: List<RoomModerationAction>,
    currentUserId: String,
    onDismiss: () -> Unit,
    onEditAnnouncement: () -> Unit,
    onApproveRequest: (RoomSeatRequest, Boolean) -> Unit,
    onToggleMod: (RoomParticipant, Boolean, Int?) -> Unit,
    onBanParticipant: (RoomParticipant, Int?) -> Unit,
    onUnban: (RoomBan) -> Unit,
    onCloseRoom: () -> Unit
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf("People (${participants.size})", "Requests (${seatRequests.size})", "Bans (${bans.size})", "Log")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = VeloraMidnight
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (isHost) "Host Controls" else "Moderator Panel", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Row {
                    TextButton(onClick = {
                        onDismiss()
                        onEditAnnouncement()
                    }) { Text("Announce", color = VeloraGold) }
                    if (isHost) {
                        IconButton(onClick = {
                            onDismiss()
                            onCloseRoom()
                        }) {
                            Icon(Icons.Rounded.PowerSettingsNew, contentDescription = "Close room", tint = VeloraCrimson)
                        }
                    }
                }
            }

            TabRow(selectedTabIndex = tabIndex, containerColor = Color.Transparent, contentColor = VeloraGold) {
                tabs.forEachIndexed { idx, title ->
                    Tab(selected = tabIndex == idx, onClick = { tabIndex = idx }, text = { Text(title, maxLines = 1) })
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (tabIndex) {
                    0 -> items(participants, key = { it.userId }) { p ->
                        val isMod = room?.moderatorIds?.contains(p.userId) == true
                        val isTargetHost = p.userId == room?.hostId
                        val seatIdx = seats.firstOrNull { it.occupied && it.userId == p.userId }?.seatIndex?.toInt()
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                    VeloraAvatar(p.avatarUrl, p.displayName, size = 34.dp)
                                    Column {
                                        Text(p.displayName, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1)
                                        RolePillBadge(
                                            label = when {
                                                isTargetHost -> "HOST"
                                                isMod -> "MOD"
                                                seatIdx != null -> "SEAT #${seatIdx + 1}"
                                                else -> "LISTENER"
                                            },
                                            accent = if (isTargetHost) VeloraGold else if (isMod) VeloraAqua else VeloraViolet
                                        )
                                    }
                                }
                                if (p.userId != currentUserId && !isTargetHost) {
                                    Row {
                                        if (isHost) {
                                            IconButton(onClick = { onToggleMod(p, !isMod, seatIdx) }) {
                                                Icon(
                                                    Icons.Rounded.Security,
                                                    contentDescription = if (isMod) "Remove mod" else "Make mod",
                                                    tint = if (isMod) VeloraAqua else Color.White.copy(alpha = 0.6f)
                                                )
                                            }
                                        }
                                        IconButton(onClick = { onBanParticipant(p, seatIdx) }) {
                                            Icon(Icons.Rounded.Block, contentDescription = "Ban user", tint = VeloraCrimson)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    1 -> if (seatRequests.isEmpty()) {
                        item { Text("No pending seat requests.", color = Color.White.copy(alpha = 0.65f)) }
                    } else {
                        items(seatRequests, key = { it.id }) { req ->
                            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(10.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${req.requesterName} → Seat #${req.seatIndex + 1}", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                                    Row {
                                        IconButton(onClick = { onApproveRequest(req, true) }) {
                                            Icon(Icons.Rounded.Check, contentDescription = "Approve", tint = VeloraEmerald)
                                        }
                                        IconButton(onClick = { onApproveRequest(req, false) }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Reject", tint = VeloraCrimson)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    2 -> if (bans.isEmpty()) {
                        item { Text("No banned users in this room.", color = Color.White.copy(alpha = 0.65f)) }
                    } else {
                        items(bans, key = { it.bannedUserId }) { ban ->
                            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(10.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        Text(ban.bannedUserName, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                        if (ban.reason.isNotBlank()) {
                                            Text(ban.reason, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.6f))
                                        }
                                    }
                                    TextButton(onClick = { onUnban(ban) }) { Text("Unban", color = VeloraGold) }
                                }
                            }
                        }
                    }
                    3 -> if (logs.isEmpty()) {
                        item { Text("No moderation actions logged yet.", color = Color.White.copy(alpha = 0.65f)) }
                    } else {
                        items(logs.take(40), key = { it.id }) { entry ->
                            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(10.dp)) {
                                Column {
                                    Text("${entry.actionType} · ${entry.actorName}", style = MaterialTheme.typography.labelMedium, color = VeloraGold)
                                    Text(
                                        listOf(entry.targetUserName, entry.reason).filter { it.isNotBlank() }.joinToString(" — "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
internal fun AudioSettingsDialog(
    outputRoute: AudioOutputRoute,
    transportState: VoiceTransportState,
    transportMessage: String?,
    hasMicPermission: Boolean,
    onSelectRoute: (AudioOutputRoute) -> Unit,
    onRequestMicPermission: () -> Unit,
    onReconnect: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Audio Settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Transport: ${transportState.name}", style = MaterialTheme.typography.labelLarge, color = VeloraAqua)
                if (!transportMessage.isNullOrBlank()) {
                    Text(transportMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AudioOutputRoute.entries.forEach { route ->
                        FilterChip(
                            selected = outputRoute == route,
                            onClick = { onSelectRoute(route) },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (route == AudioOutputRoute.SPEAKER) Icons.Rounded.VolumeUp else Icons.Rounded.PhoneInTalk,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(route.label) }
                        )
                    }
                }
                if (!hasMicPermission) {
                    TextButton(onClick = onRequestMicPermission) { Text("Grant Microphone Permission", color = VeloraGold) }
                }
                TextButton(onClick = onReconnect) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reconnect LiveKit Audio")
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}

@Composable
internal fun ShareRoomDialog(
    room: LiveRoom,
    context: Context,
    onCopied: () -> Unit,
    onDismiss: () -> Unit
) {
    val code = room.roomCode.ifBlank { room.id }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Share Room") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(room.title, style = MaterialTheme.typography.titleMedium, color = VeloraGold)
                Text("Room ID: $code", style = MaterialTheme.typography.labelLarge)
                Text("Link: velora://room/${room.id}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        copyRoomCode(context, code)
                        onCopied()
                    }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy ID")
                    }
                    TextButton(onClick = {
                        shareRoomLink(context, room)
                        onDismiss()
                    }) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Share Link")
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
internal fun PrivatePasswordDialog(
    errorText: String?,
    onSubmit: (String) -> Unit,
    onCancel: () -> Unit
) {
    var pwd by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Private Room Password") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Enter the host's room password to join.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = pwd,
                    onValueChange = { pwd = it.take(32) },
                    label = { Text("Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                errorText?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = VeloraCrimson)
                }
            }
        },
        confirmButton = {
            TextButton(enabled = pwd.isNotBlank(), onClick = { onSubmit(pwd) }) {
                Text(stringResource(R.string.action_join))
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}
