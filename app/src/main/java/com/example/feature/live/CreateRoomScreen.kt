package com.example.feature.live

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.common.VeloraConstants
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.VeloraBackdrop
import com.example.core.designsystem.VeloraGradientButton
import com.example.core.designsystem.roomCoverDrawableRes
import com.example.ui.theme.VeloraCrimson
import com.example.ui.theme.VeloraGold

@Composable
fun CreateRoomScreen(
    onBack: () -> Unit,
    onCreate: (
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
        onError: (String) -> Unit
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var announcement by remember { mutableStateOf("Welcome to the stage! Keep the conversation respectful.") }
    var category by remember { mutableStateOf("Lounge") }
    var coverKey by remember { mutableStateOf("lounge") }
    var seatCount by remember { mutableIntStateOf(8) }
    var privateRoom by remember { mutableStateOf(false) }
    var roomPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var language by remember { mutableStateOf("English") }
    var country by remember { mutableStateOf("Global") }
    var validationError by remember { mutableStateOf<String?>(null) }
    var creating by remember { mutableStateOf(false) }

    val isPasswordInvalid = privateRoom && roomPassword.isNotEmpty() && roomPassword.trim().length < 4
    val canSubmit = title.trim().length >= 2 && !isPasswordInvalid && !creating

    VeloraBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Text(
                    text = stringResource(R.string.live_create_room),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Cover selection
            Text("Stage Cover", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf("lounge" to "Velvet Lounge", "gala" to "Rooftop Gala", "stage" to "Neon Stage").forEach { (key, label) ->
                    val selected = coverKey == key
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) VeloraGold else MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { coverKey = key }
                            .padding(6.dp)
                    ) {
                        Image(
                            painter = painterResource(roomCoverDrawableRes(key)),
                            contentDescription = label,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) VeloraGold else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { if (it.length <= 80) title = it },
                        label = { Text("Room Name (2–80 chars)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("create_room_title_input")
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { if (it.length <= 300) description = it },
                        label = { Text("Description (optional)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = announcement,
                        onValueChange = { if (it.length <= 240) announcement = it },
                        label = { Text("Room Announcement") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Text("Category", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VeloraConstants.ROOM_CATEGORIES.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = VeloraGold.copy(alpha = 0.22f))
                    )
                }
            }

            Text("Microphone Seats", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(8, 16).forEach { count ->
                    FilterChip(
                        selected = seatCount == count,
                        onClick = { seatCount = count },
                        label = { Text("$count Seats") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = VeloraGold.copy(alpha = 0.22f))
                    )
                }
            }

            Text("Language", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VeloraConstants.LANGUAGES.forEach { lang ->
                    FilterChip(
                        selected = language == lang,
                        onClick = { language = lang },
                        label = { Text(lang) }
                    )
                }
            }

            Text("Country / Region", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VeloraConstants.COUNTRIES.forEach { item ->
                    FilterChip(
                        selected = country == item,
                        onClick = { country = item },
                        label = { Text(item) }
                    )
                }
            }

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Private Room", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("Restrict entry for invite-only or password-locked sessions", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = privateRoom, onCheckedChange = { privateRoom = it })
                    }
                    if (privateRoom) {
                        OutlinedTextField(
                            value = roomPassword,
                            onValueChange = { if (it.length <= 32) roomPassword = it },
                            label = { Text("Room Password (optional, 4–32 chars)") },
                            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = VeloraGold) },
                            trailingIcon = {
                                IconButton(onClick = { showPassword = !showPassword }) {
                                    Icon(
                                        imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = "Toggle password visibility"
                                    )
                                }
                            },
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            isError = isPasswordInvalid,
                            supportingText = if (isPasswordInvalid) {
                                { Text("Password must be at least 4 characters.") }
                            } else {
                                { Text("Stored as a salted SHA-256 hash — never exposed publicly.") }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("create_room_password_input")
                        )
                    }
                }
            }

            validationError?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = VeloraCrimson)
            }

            VeloraGradientButton(
                text = "Go Live Now",
                icon = Icons.Rounded.Mic,
                enabled = canSubmit,
                loading = creating,
                testTag = "confirm_create_room_button",
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    validationError = null
                    creating = true
                    onCreate(
                        title,
                        description,
                        announcement,
                        category,
                        coverKey,
                        seatCount,
                        privateRoom,
                        roomPassword,
                        language,
                        country
                    ) { errorMsg ->
                        creating = false
                        validationError = errorMsg
                    }
                }
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}
