package com.example.feature.admin

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.common.AdminLogic
import com.example.core.common.UserRole
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.RolePillBadge
import com.example.core.designsystem.VeloraBackdrop
import com.example.core.designsystem.VeloraGradientButton
import com.example.ui.theme.VeloraAqua
import com.example.ui.theme.VeloraCrimson
import com.example.ui.theme.VeloraEmerald
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraObsidian
import com.example.ui.theme.VeloraViolet
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Separate secure Administrator Authentication & Session Verification gate.
 * Public admin registration is strictly disabled. Re-verifies Firebase ID token,
 * displays MFA enrollment state, supports optional Email/Password sign-in & recovery,
 * and enforces 30-minute inactivity session locking.
 */
@Composable
fun AdminAuthGateScreen(
    effectiveRole: UserRole,
    isBootstrapAdmin: Boolean,
    sessionExpired: Boolean,
    onBack: () -> Unit,
    onVerified: () -> Unit
) {
    val auth = remember { Firebase.auth }
    val currentUser = auth.currentUser
    val scope = rememberCoroutineScope()

    var email by remember { mutableStateOf(currentUser?.email.orEmpty()) }
    var password by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showEmailForm by remember { mutableStateOf(false) }

    val mfaCount = remember(currentUser) {
        runCatching { currentUser?.multiFactor?.enrolledFactors?.size ?: 0 }.getOrDefault(0)
    }
    val hasConsoleRole = AdminLogic.canAccessAdminConsole(effectiveRole, isBootstrapAdmin)

    VeloraBackdrop {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("admin_gate_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Text(
                        text = stringResource(R.string.admin_auth_title),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                    RolePillBadge(
                        label = if (hasConsoleRole) effectiveRole.label else "Restricted",
                        accent = if (hasConsoleRole) VeloraGold else VeloraCrimson
                    )
                }

                // Luxury command hero header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_admin_command_banner_1797806186448),
                        contentDescription = stringResource(R.string.cd_admin_command_banner),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        VeloraObsidian.copy(alpha = 0.25f),
                                        VeloraObsidian.copy(alpha = 0.92f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = VeloraGold, modifier = Modifier.size(20.dp))
                            Text(
                                text = "VELORA COMMAND",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = VeloraGold
                            )
                        }
                        Text(
                            text = stringResource(R.string.admin_auth_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }

                if (sessionExpired) {
                    GlassCard(modifier = Modifier.fillMaxWidth(), goldBorder = true) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = VeloraGold)
                            Text(
                                text = "Session locked after 30 minutes of inactivity. Re-verify credentials to continue.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Current Google / Firebase Admin Session Verification Card
                GlassCard(modifier = Modifier.fillMaxWidth(), goldBorder = hasConsoleRole) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = VeloraEmerald)
                            Text(
                                text = "Active Session Verification",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "Account: ${currentUser?.email ?: "Not signed in"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RolePillBadge(
                                label = if (currentUser?.isEmailVerified == true) "Email Verified" else "Unverified",
                                accent = if (currentUser?.isEmailVerified == true) VeloraEmerald else VeloraCrimson
                            )
                            RolePillBadge(
                                label = if (mfaCount > 0) "MFA: $mfaCount enrolled" else "MFA: Not enrolled",
                                accent = if (mfaCount > 0) VeloraAqua else VeloraViolet
                            )
                        }

                        VeloraGradientButton(
                            text = "Verify & Enter Command Center",
                            icon = Icons.Rounded.Shield,
                            loading = loading && !showEmailForm,
                            enabled = hasConsoleRole && currentUser != null && !loading,
                            testTag = "admin_verify_session_button",
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                scope.launch {
                                    loading = true
                                    errorMessage = null
                                    statusMessage = null
                                    runCatching {
                                        currentUser?.getIdToken(true)?.await()
                                    }.onSuccess {
                                        if (hasConsoleRole) {
                                            onVerified()
                                        } else {
                                            errorMessage = "Your account does not hold Staff, Moderator, Admin, or Super Admin access."
                                        }
                                    }.onFailure { err ->
                                        errorMessage = err.localizedMessage ?: "Unable to refresh security token."
                                    }
                                    loading = false
                                }
                            }
                        )

                        if (!hasConsoleRole) {
                            Text(
                                text = "Access denied: Standard accounts cannot access administrative routes. Public administrator registration is disabled.",
                                style = MaterialTheme.typography.bodySmall,
                                color = VeloraCrimson
                            )
                        }
                    }
                }

                // Optional Dedicated Email / Password Admin Login + Password Recovery
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Admin Email & Password",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            TextButton(
                                onClick = { showEmailForm = !showEmailForm },
                                modifier = Modifier.testTag("toggle_admin_email_form")
                            ) {
                                Text(if (showEmailForm) "Hide" else "Expand")
                            }
                        }

                        if (showEmailForm) {
                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it },
                                label = { Text("Admin Email") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                modifier = Modifier.fillMaxWidth().testTag("admin_email_input")
                            )
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                label = { Text("Password") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                modifier = Modifier.fillMaxWidth().testTag("admin_password_input")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (email.isBlank()) {
                                            errorMessage = "Enter your administrator email first."
                                            return@OutlinedButton
                                        }
                                        scope.launch {
                                            loading = true
                                            errorMessage = null
                                            statusMessage = null
                                            runCatching {
                                                auth.sendPasswordResetEmail(email.trim()).await()
                                            }.onSuccess {
                                                statusMessage = "Password reset link sent if account exists."
                                            }.onFailure { err ->
                                                errorMessage = err.localizedMessage ?: "Reset request failed."
                                            }
                                            loading = false
                                        }
                                    },
                                    enabled = !loading,
                                    modifier = Modifier.weight(1f).testTag("admin_reset_password_button")
                                ) {
                                    Text("Recover")
                                }
                                VeloraGradientButton(
                                    text = "Sign In",
                                    loading = loading && showEmailForm,
                                    enabled = email.isNotBlank() && password.length >= 6 && !loading,
                                    testTag = "admin_email_signin_button",
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        scope.launch {
                                            loading = true
                                            errorMessage = null
                                            statusMessage = null
                                            runCatching {
                                                auth.signInWithEmailAndPassword(email.trim(), password).await()
                                                auth.currentUser?.getIdToken(true)?.await()
                                            }.onSuccess {
                                                password = ""
                                                if (AdminLogic.canAccessAdminConsole(effectiveRole, isBootstrapAdmin)) {
                                                    onVerified()
                                                } else {
                                                    statusMessage = "Authenticated. Verify role claim or return if unauthorized."
                                                }
                                            }.onFailure { err ->
                                                errorMessage = err.localizedMessage
                                                    ?: "Email/Password sign-in failed. Confirm provider is enabled in Firebase Console."
                                            }
                                            loading = false
                                        }
                                    }
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = VeloraGold, modifier = Modifier.size(18.dp))
                            Text(
                                text = stringResource(R.string.admin_auth_provider_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                statusMessage?.let { msg ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(msg, style = MaterialTheme.typography.bodySmall, color = VeloraEmerald)
                    }
                }
                errorMessage?.let { msg ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(msg, style = MaterialTheme.typography.bodySmall, color = VeloraCrimson)
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
