package com.example.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.core.common.VeloraConstants
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.RolePillBadge
import com.example.core.designsystem.VeloraAvatar
import com.example.core.designsystem.VeloraBackdrop
import com.example.core.designsystem.VeloraGradientButton
import com.example.data.repositories.UserRepository
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraRose
import com.example.ui.theme.VeloraViolet
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch
import java.util.Calendar

private fun isAdultDob(raw: String): Boolean {
    val match = Regex("^(\\d{4})-(\\d{2})-(\\d{2})$").matchEntire(raw.trim()) ?: return false
    val year = match.groupValues[1].toIntOrNull() ?: return false
    val month = match.groupValues[2].toIntOrNull() ?: return false
    val day = match.groupValues[3].toIntOrNull() ?: return false
    if (month !in 1..12 || day !in 1..31 || year < 1900) return false

    val today = Calendar.getInstance()
    val currentYear = today.get(Calendar.YEAR)
    val currentMonth = today.get(Calendar.MONTH) + 1
    val currentDay = today.get(Calendar.DAY_OF_MONTH)
    var age = currentYear - year
    if (currentMonth < month || (currentMonth == month && currentDay < day)) {
        age -= 1
    }
    return age >= 18
}

@Composable
fun ProfileSetupScreen(
    user: FirebaseUser,
    userRepository: UserRepository,
    onSetupComplete: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val defaultHandle = remember(user.uid, user.displayName) {
        (user.displayName ?: "velora")
            .lowercase()
            .replace(Regex("[^a-z0-9_]"), "_")
            .trim('_')
            .ifBlank { "velora" }
            .take(24) + "_" + user.uid.take(4).lowercase()
    }

    var displayName by remember { mutableStateOf(user.displayName?.trim().orEmpty().take(60)) }
    var username by remember { mutableStateOf(defaultHandle) }
    var bio by remember { mutableStateOf("") }
    var dateOfBirth by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("Global") }
    var language by remember { mutableStateOf("English") }
    var termsAccepted by remember { mutableStateOf(false) }
    var ageConfirmed by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val dobValid = dateOfBirth.isBlank() || isAdultDob(dateOfBirth)
    val handleValid = username.trim().lowercase().matches(Regex("^[a-z0-9_]{2,40}$"))
    val formValid = displayName.trim().length in 1..60 &&
        handleValid &&
        dobValid &&
        termsAccepted &&
        ageConfirmed

    VeloraBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 500.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RolePillBadge(
                        label = "Step 2 · Profile Setup",
                        accent = VeloraGold,
                        icon = Icons.Rounded.AutoAwesome
                    )
                    IconButton(
                        onClick = {
                            signOutVelora(credentialManager, scope, onSignOut)
                        },
                        modifier = Modifier.testTag("setup_sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = stringResource(R.string.profile_sign_out),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                VeloraAvatar(
                    imageUrl = user.photoUrl?.toString(),
                    displayName = displayName.ifBlank { user.email ?: "V" },
                    size = 88.dp,
                    ringColors = listOf(VeloraGold, VeloraRose, VeloraViolet),
                    showOnlineDot = true
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.setup_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.setup_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    if (!user.email.isNullOrBlank()) {
                        Text(
                            text = user.email ?: "",
                            style = MaterialTheme.typography.labelSmall,
                            color = VeloraGold
                        )
                    }
                }

                GlassCard(modifier = Modifier.fillMaxWidth(), goldBorder = true) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { if (it.length <= 60) displayName = it },
                            label = { Text("Display Name") },
                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = VeloraGold) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = VeloraGold,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.16f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("setup_display_name_input")
                        )

                        OutlinedTextField(
                            value = username,
                            onValueChange = {
                                val cleaned = it.lowercase().filter { ch -> ch.isLetterOrDigit() || ch == '_' }
                                if (cleaned.length <= 40) username = cleaned
                            },
                            label = { Text("Username Handle") },
                            prefix = { Text("@", color = VeloraGold) },
                            leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null, tint = VeloraViolet) },
                            supportingText = {
                                Text(
                                    if (handleValid) "Unique handle looks great" else "2-40 lowercase letters, numbers, or _",
                                    color = if (handleValid) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                                )
                            },
                            isError = username.isNotEmpty() && !handleValid,
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = VeloraGold,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.16f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("setup_username_input")
                        )

                        OutlinedTextField(
                            value = bio,
                            onValueChange = { if (it.length <= 240) bio = it },
                            label = { Text("Short Bio (optional)") },
                            supportingText = { Text("${bio.length}/240") },
                            maxLines = 3,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = VeloraGold,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.16f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("setup_bio_input")
                        )

                        OutlinedTextField(
                            value = dateOfBirth,
                            onValueChange = { if (it.length <= 10) dateOfBirth = it },
                            label = { Text("Date of Birth (YYYY-MM-DD, optional)") },
                            placeholder = { Text("1998-05-21") },
                            leadingIcon = { Icon(Icons.Rounded.Cake, contentDescription = null, tint = VeloraRose) },
                            supportingText = {
                                if (dateOfBirth.isNotBlank() && !dobValid) {
                                    Text("Must be YYYY-MM-DD and at least 18 years old", color = MaterialTheme.colorScheme.error)
                                } else {
                                    Text("Stored privately — never shown on your public profile")
                                }
                            },
                            isError = dateOfBirth.isNotBlank() && !dobValid,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = VeloraGold,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.16f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("setup_dob_input")
                        )

                        Text("Country", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VeloraConstants.COUNTRIES.forEach { item ->
                                FilterChip(
                                    selected = country == item,
                                    onClick = { country = item },
                                    label = { Text(item) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = VeloraGold.copy(alpha = 0.22f)
                                    )
                                )
                            }
                        }

                        Text("Language", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VeloraConstants.LANGUAGES.forEach { item ->
                                FilterChip(
                                    selected = language == item,
                                    onClick = { language = item },
                                    label = { Text(item) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = VeloraRose.copy(alpha = 0.22f)
                                    )
                                )
                            }
                        }
                    }
                }

                // Consent card
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { ageConfirmed = !ageConfirmed },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = ageConfirmed,
                                onCheckedChange = { ageConfirmed = it },
                                colors = CheckboxDefaults.colors(checkedColor = VeloraGold)
                            )
                            Text(
                                text = stringResource(R.string.setup_age_confirm),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { termsAccepted = !termsAccepted },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = termsAccepted,
                                onCheckedChange = { termsAccepted = it },
                                colors = CheckboxDefaults.colors(checkedColor = VeloraGold)
                            )
                            Text(
                                text = stringResource(R.string.setup_terms_confirm),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                if (errorMessage != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.error.copy(alpha = 0.16f))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = errorMessage ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                VeloraGradientButton(
                    text = stringResource(R.string.setup_complete_cta),
                    icon = Icons.Rounded.CheckCircle,
                    enabled = formValid && !isSaving,
                    loading = isSaving,
                    testTag = "setup_complete_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        errorMessage = null
                        isSaving = true
                        scope.launch {
                            val res = userRepository.completeProfileSetup(
                                user = user,
                                displayName = displayName,
                                username = username,
                                bio = bio,
                                country = country,
                                language = language,
                                dateOfBirth = dateOfBirth,
                                termsAccepted = termsAccepted,
                                ageVerified = ageConfirmed
                            )
                            isSaving = false
                            res.onSuccess {
                                onSetupComplete()
                            }.onFailure { err ->
                                errorMessage = err.localizedMessage ?: "Failed to save profile. Please retry."
                            }
                        }
                    }
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
