package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.common.UiState
import com.example.core.database.PreferencesStore
import com.example.core.designsystem.ErrorStatePanel
import com.example.core.designsystem.VeloraBackdrop
import com.example.core.network.unwrapFirestoreError
import com.example.data.models.UserProfile
import com.example.data.repositories.UserRepository
import com.example.feature.auth.AuthScreen
import com.example.feature.auth.ProfileSetupScreen
import com.example.feature.auth.signOutVelora
import com.example.feature.main.VeloraAppShell
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val deepLinkRoomId = intent?.data?.let { uri ->
            if (uri.scheme == "velora" && uri.host == "room") {
                val seg = uri.lastPathSegment?.trim().orEmpty()
                if (seg.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) seg else null
            } else null
        }
        setContent {
            VeloraRoot(initialDeepLinkRoomId = deepLinkRoomId)
        }
    }
}

@Composable
private fun VeloraRoot(initialDeepLinkRoomId: String? = null) {
    val context = LocalContext.current
    val prefsStore = remember(context) { PreferencesStore(context.applicationContext) }
    val darkTheme by prefsStore.darkTheme.collectAsStateWithLifecycle(initialValue = true)

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    VeloraTheme(darkTheme = darkTheme) {
        val user = currentUser
        if (user == null) {
            AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        } else {
            key(user.uid) {
                AuthenticatedGate(
                    user = user,
                    prefsStore = prefsStore,
                    darkTheme = darkTheme,
                    initialDeepLinkRoomId = initialDeepLinkRoomId,
                    onSignedOut = { currentUser = null }
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedGate(
    user: FirebaseUser,
    prefsStore: PreferencesStore,
    darkTheme: Boolean,
    initialDeepLinkRoomId: String? = null,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val userRepository = remember(context) { UserRepository(context.applicationContext) }
    var retryToken by remember { mutableIntStateOf(0) }

    val profileState by remember(user.uid, retryToken) {
        userRepository.observeProfile(user.uid)
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .catch { err ->
                val root = unwrapFirestoreError(err)
                emit(UiState.Error(root.message ?: "Unable to verify profile status."))
            }
    }.collectAsStateWithLifecycle(initialValue = UiState.Loading)

    when (val state = profileState) {
        UiState.Loading -> VeloraBackdrop {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = VeloraGold, strokeWidth = 3.dp)
            }
        }
        is UiState.Error -> VeloraBackdrop {
            androidx.compose.foundation.layout.Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
            ) {
                ErrorStatePanel(
                    message = state.message,
                    onRetry = { retryToken += 1 }
                )
                androidx.compose.material3.TextButton(
                    onClick = { signOutVelora(credentialManager, scope, onSignedOut) },
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    androidx.compose.material3.Text(
                        text = androidx.compose.ui.res.stringResource(R.string.profile_sign_out),
                        color = VeloraGold
                    )
                }
            }
        }
        is UiState.Success -> {
            if (state.data == null) {
                ProfileSetupScreen(
                    user = user,
                    userRepository = userRepository,
                    onSetupComplete = { retryToken += 1 },
                    onSignOut = {
                        signOutVelora(credentialManager, scope, onSignedOut)
                    }
                )
            } else {
                VeloraAppShell(
                    currentUserId = user.uid,
                    prefsStore = prefsStore,
                    darkTheme = darkTheme,
                    initialDeepLinkRoomId = initialDeepLinkRoomId
                )
            }
        }
    }
}
