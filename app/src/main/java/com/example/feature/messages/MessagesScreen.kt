package com.example.feature.messages

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.designsystem.EmptyStatePanel
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.VeloraAvatar
import com.example.core.designsystem.VeloraBackdrop
import com.example.data.models.Conversation
import com.example.data.models.FriendRequest
import com.example.data.models.NotificationItem
import com.example.data.repositories.MessagingRepository
import com.example.ui.theme.VeloraCrimson
import com.example.ui.theme.VeloraEmerald
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraViolet
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun MessagesScreen(
    currentUserId: String,
    conversations: List<Conversation>,
    friendRequests: List<FriendRequest>,
    notifications: List<NotificationItem>,
    initialTab: Int = 0,
    onOpenConversation: (String) -> Unit,
    onRespondRequest: (String, Boolean) -> Unit,
    onMarkNotificationRead: (String) -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    val pendingRequests = friendRequests.filter { it.status == "PENDING" }
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 16.dp, start = 16.dp, end = 16.dp)
    ) {
        Text(
            text = stringResource(R.string.messages_title),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.Transparent,
            contentColor = VeloraGold
        ) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(stringResource(R.string.messages_tab_chats)) })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("${stringResource(R.string.messages_tab_requests)} (${pendingRequests.size})") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text(stringResource(R.string.messages_tab_alerts)) })
        }

        when (selectedTab) {
            0 -> {
                if (conversations.isEmpty()) {
                    Box(modifier = Modifier.padding(top = 20.dp)) {
                        EmptyStatePanel(
                            icon = Icons.Rounded.ChatBubbleOutline,
                            title = "No Private Chats",
                            subtitle = stringResource(R.string.messages_empty)
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(top = 14.dp, bottom = 104.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(conversations, key = { it.id }) { convo ->
                            val otherUid = convo.participantIds.firstOrNull { it != currentUserId }.orEmpty()
                            val otherName = convo.participantNames[otherUid] ?: "Velora Member"
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { onOpenConversation(convo.id) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    VeloraAvatar(null, otherName, size = 48.dp)
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(otherName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                        Text(
                                            text = convo.lastMessage.ifBlank { "Say hello!" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    convo.updatedAt?.toDate()?.let { d ->
                                        Text(timeFmt.format(d), style = MaterialTheme.typography.labelSmall, color = VeloraGold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                if (pendingRequests.isEmpty()) {
                    Box(modifier = Modifier.padding(top = 20.dp)) {
                        EmptyStatePanel(
                            icon = Icons.Rounded.PersonAdd,
                            title = "No Pending Requests",
                            subtitle = "Friend requests sent to you will appear here."
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(top = 14.dp, bottom = 104.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(pendingRequests, key = { it.id }) { req ->
                            val isIncoming = req.receiverId == currentUserId
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    VeloraAvatar(req.senderAvatarUrl, req.senderName, size = 46.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(req.senderName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                        Text(
                                            if (isIncoming) "Sent you a friend request" else "Awaiting response",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isIncoming) {
                                        IconButton(onClick = { onRespondRequest(req.id, true) }) {
                                            Icon(Icons.Rounded.Check, contentDescription = stringResource(R.string.action_accept), tint = VeloraEmerald)
                                        }
                                        IconButton(onClick = { onRespondRequest(req.id, false) }) {
                                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_reject), tint = VeloraCrimson)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                if (notifications.isEmpty()) {
                    Box(modifier = Modifier.padding(top = 20.dp)) {
                        EmptyStatePanel(
                            icon = Icons.Rounded.Notifications,
                            title = "All Caught Up",
                            subtitle = "Gift alerts, room invites, host/agency status updates, and announcements will appear here."
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(top = 14.dp, bottom = 104.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(notifications, key = { it.id }) { n ->
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                goldBorder = !n.readFlag,
                                onClick = { if (!n.readFlag) onMarkNotificationRead(n.id) }
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(n.title, style = MaterialTheme.typography.titleSmall, color = if (!n.readFlag) VeloraGold else MaterialTheme.colorScheme.onSurface)
                                    Text(n.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatThreadScreen(
    conversation: Conversation?,
    conversationId: String,
    currentUserId: String,
    messagingRepository: MessagingRepository,
    onBack: () -> Unit,
    onBlockUser: (String, String) -> Unit,
    onReportUser: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val messages by remember(conversationId, currentUserId) {
        messagingRepository.observeMessages(conversationId, currentUserId)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    var draft by remember { mutableStateOf("") }
    val otherUid = conversation?.participantIds?.firstOrNull { it != currentUserId }.orEmpty()
    val otherName = conversation?.participantNames?.get(otherUid) ?: "Conversation"

    VeloraBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back), tint = MaterialTheme.colorScheme.onBackground)
                    }
                    VeloraAvatar(null, otherName, size = 38.dp)
                    Text(
                        text = otherName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(start = 10.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (otherUid.isNotBlank()) {
                    Row {
                        IconButton(onClick = { onReportUser(otherUid) }) {
                            Icon(Icons.Rounded.Flag, contentDescription = stringResource(R.string.action_report), tint = VeloraGold)
                        }
                        IconButton(onClick = { onBlockUser(otherUid, otherName); onBack() }) {
                            Icon(Icons.Rounded.Block, contentDescription = stringResource(R.string.action_block), tint = VeloraCrimson)
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    val isMine = msg.senderId == currentUserId
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isMine) VeloraViolet.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.1f)
                                )
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { if (it.length <= 1000) draft = it },
                    placeholder = { Text("Write a message…") },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f).testTag("dm_input")
                )
                IconButton(
                    onClick = {
                        val participants = conversation?.participantIds ?: return@IconButton
                        if (draft.isNotBlank()) {
                            val toSend = draft
                            draft = ""
                            scope.launch {
                                messagingRepository.sendDirectMessage(conversationId, participants, toSend)
                            }
                        }
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = stringResource(R.string.action_send), tint = VeloraGold)
                }
            }
        }
    }
}
