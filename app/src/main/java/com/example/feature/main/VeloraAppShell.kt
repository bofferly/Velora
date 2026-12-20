package com.example.feature.main

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.core.billing.VeloraBillingManager
import com.example.core.common.AdminLogic
import com.example.core.common.UiState
import com.example.core.common.VeloraConstants
import com.example.core.database.PreferencesStore
import com.example.core.designsystem.VeloraBackdrop
import com.example.core.navigation.AppRoutes
import com.example.data.repositories.BusinessEcosystemRepository
import com.example.data.repositories.EconomyAndBusinessRepository
import com.example.data.repositories.LiveRoomRepository
import com.example.data.repositories.MessagingRepository
import com.example.data.repositories.SuperAdminRepository
import com.example.data.repositories.UserRepository
import com.example.feature.admin.AdminAuthGateScreen
import com.example.feature.admin.SuperAdminCommandScreen
import com.example.feature.auth.signOutVelora
import com.example.feature.business.AgencyPortalScreen
import com.example.feature.business.BdPortalScreen
import com.example.feature.business.HostPortalScreen
import com.example.feature.business.SettingsScreen
import com.example.feature.discover.DiscoverScreen
import com.example.feature.economy.DailyTasksScreen
import com.example.feature.economy.GiftStoreScreen
import com.example.feature.economy.LeaderboardsScreen
import com.example.feature.economy.LevelsScreen
import com.example.feature.economy.VipScreen
import com.example.feature.economy.WalletScreen
import com.example.feature.home.HomeScreen
import com.example.feature.live.CreateRoomScreen
import com.example.feature.live.LiveListScreen
import com.example.feature.live.LiveRoomScreen
import com.example.feature.live.LiveRoomViewModel
import com.example.feature.messages.ChatThreadScreen
import com.example.feature.messages.MessagesScreen
import com.example.feature.profile.EditProfileScreen
import com.example.feature.profile.ProfileScreen
import com.example.ui.theme.VeloraGlassFillStrong
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraRose
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private data class NavTabItem(
    val route: String,
    val labelRes: Int,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector
)

private val NAV_TABS = listOf(
    NavTabItem(AppRoutes.HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
    NavTabItem(AppRoutes.DISCOVER, R.string.nav_discover, Icons.Rounded.Explore, Icons.Outlined.Explore),
    NavTabItem(AppRoutes.LIVE, R.string.nav_live, Icons.Rounded.GraphicEq, Icons.Outlined.GraphicEq),
    NavTabItem(AppRoutes.MESSAGES, R.string.nav_messages, Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    NavTabItem(AppRoutes.PROFILE, R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.Person),
)

@Composable
fun VeloraAppShell(
    currentUserId: String,
    prefsStore: PreferencesStore,
    darkTheme: Boolean,
    initialDeepLinkRoomId: String? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val db = remember(context) {
        FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id))
    }

    val vm: VeloraMainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val instance = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                VeloraMainViewModel(
                    userRepository = UserRepository(instance),
                    liveRoomRepository = LiveRoomRepository(instance),
                    messagingRepository = MessagingRepository(instance),
                    economyRepository = EconomyAndBusinessRepository(instance),
                    businessRepository = BusinessEcosystemRepository(instance),
                    superAdminRepository = SuperAdminRepository(instance),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: AppRoutes.HOME
    val showChrome = currentRoute in AppRoutes.PRIMARY_TABS

    val snackbarHostState = remember { SnackbarHostState() }
    val toast by vm.toastMessage.collectAsStateWithLifecycle()
    LaunchedEffect(toast) {
        val msg = toast ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearToast()
    }

    var deepLinkConsumed by remember(initialDeepLinkRoomId) { mutableStateOf(false) }
    LaunchedEffect(initialDeepLinkRoomId) {
        val targetId = initialDeepLinkRoomId
        if (!targetId.isNullOrBlank() && !deepLinkConsumed) {
            deepLinkConsumed = true
            vm.findRoomByCodeOrId(targetId) { roomId ->
                navController.navigate(AppRoutes.liveRoom(roomId))
            }
        }
    }

    val profileState by vm.currentProfile.collectAsStateWithLifecycle()
    val currentProfile = (profileState as? UiState.Success)?.data
    val roomsState by vm.liveRooms.collectAsStateWithLifecycle()
    val membersState by vm.visibleProfiles.collectAsStateWithLifecycle()
    val conversations by vm.conversations.collectAsStateWithLifecycle()
    val friendRequests by vm.friendRequests.collectAsStateWithLifecycle()
    val notifications by vm.notifications.collectAsStateWithLifecycle()
    val blockedUsers by vm.blockedUsers.collectAsStateWithLifecycle()
    val wallet by vm.wallet.collectAsStateWithLifecycle()
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val gifts by vm.giftCatalog.collectAsStateWithLifecycle()
    val coinPackages by vm.coinPackages.collectAsStateWithLifecycle()
    val vipPackages by vm.vipPackages.collectAsStateWithLifecycle()
    val dailyTasks by vm.dailyTasks.collectAsStateWithLifecycle()
    val weeklyLb by vm.weeklyLeaderboard.collectAsStateWithLifecycle()
    val monthlyLb by vm.monthlyLeaderboard.collectAsStateWithLifecycle()
    val myHostApps by vm.myHostApplications.collectAsStateWithLifecycle()
    val activeAgencies by vm.activeAgencies.collectAsStateWithLifecycle()
    val ownedAgencies by vm.ownedAgencies.collectAsStateWithLifecycle()
    val bdAgencies by vm.bdAgencies.collectAsStateWithLifecycle()
    val myAgencyApps by vm.myAgencyApplications.collectAsStateWithLifecycle()
    val giftsSent by vm.giftsSent.collectAsStateWithLifecycle()
    val economyStats by vm.economyStats.collectAsStateWithLifecycle()
    val vipMembership by vm.vipMembership.collectAsStateWithLifecycle()
    val vipHistory by vm.vipHistory.collectAsStateWithLifecycle()
    val levelConfigs by vm.levelConfigs.collectAsStateWithLifecycle()
    val achievements by vm.achievements.collectAsStateWithLifecycle()
    val myPurchases by vm.myPurchases.collectAsStateWithLifecycle()
    val soundEffects by prefsStore.soundEffects.collectAsStateWithLifecycle(initialValue = true)
    val notificationsEnabled by prefsStore.notificationsEnabled.collectAsStateWithLifecycle(initialValue = true)

    val billingManager = remember(context, currentUserId) {
        VeloraBillingManager(context.applicationContext) { productId, token, orderId, isSub, onVerified ->
            vm.verifyPlayPurchase(productId, token, orderId, isSub, onVerified)
        }
    }
    val billingState by billingManager.connectionState.collectAsStateWithLifecycle()
    val billingMessage by billingManager.statusMessage.collectAsStateWithLifecycle()
    val productDetailsMap by billingManager.productDetails.collectAsStateWithLifecycle()

    DisposableEffect(billingManager) {
        onDispose { billingManager.release() }
    }

    LaunchedEffect(coinPackages, vipPackages) {
        val inAppSkus = coinPackages.map { it.playProductId }.filter { it.isNotBlank() }
        val subSkus = vipPackages.map { it.playProductId }.filter { it.isNotBlank() }
        billingManager.connect(inAppSkus, subSkus)
    }

    var discoverCategory by remember { mutableStateOf("All") }
    var messagesInitialTab by remember { mutableIntStateOf(0) }
    var reportTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    fun navigateTab(route: String) {
        navController.navigate(route) {
            popUpTo(AppRoutes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    VeloraBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 680.dp && showChrome
            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NavigationRail(
                        containerColor = VeloraGlassFillStrong,
                        modifier = Modifier.fillMaxHeight().statusBarsPadding()
                    ) {
                        NAV_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) }
                            )
                        }
                    }
                }

                Scaffold(
                    containerColor = Color.Transparent,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    modifier = Modifier.weight(1f).fillMaxHeight()
                ) { _ ->
                    Box(modifier = Modifier.fillMaxSize()) {
                        NavHost(
                            navController = navController,
                            startDestination = AppRoutes.HOME,
                            modifier = Modifier
                                .fillMaxSize()
                                .then(if (showChrome) Modifier.statusBarsPadding() else Modifier)
                        ) {
                            composable(AppRoutes.HOME) {
                                HomeScreen(
                                    profileState = profileState,
                                    roomsState = roomsState,
                                    membersState = membersState,
                                    wallet = wallet,
                                    dailyTasks = dailyTasks,
                                    unreadNotifications = vm.unreadNotificationCount(notifications),
                                    onCreateRoom = { navController.navigate(AppRoutes.CREATE_ROOM) },
                                    onOpenRoom = { navController.navigate(AppRoutes.liveRoom(it)) },
                                    onOpenLive = { navigateTab(AppRoutes.LIVE) },
                                    onOpenDiscover = { navigateTab(AppRoutes.DISCOVER) },
                                    onOpenWallet = { navController.navigate(AppRoutes.WALLET) },
                                    onOpenRewards = { navController.navigate(AppRoutes.DAILY_TASKS) },
                                    onOpenLeaderboard = { navController.navigate(AppRoutes.LEADERBOARDS) },
                                    onOpenVip = { navController.navigate(AppRoutes.VIP) },
                                    onOpenNotifications = {
                                        messagesInitialTab = 2
                                        navigateTab(AppRoutes.MESSAGES)
                                    },
                                    onOpenProfile = { navigateTab(AppRoutes.PROFILE) },
                                    onCategorySelected = { cat ->
                                        discoverCategory = cat
                                        navigateTab(AppRoutes.DISCOVER)
                                    },
                                    onMessageMember = { member ->
                                        vm.startConversation(member, currentProfile) { convoId ->
                                            navController.navigate(AppRoutes.chatThread(convoId))
                                        }
                                    }
                                )
                            }

                            composable(AppRoutes.DISCOVER) {
                                DiscoverScreen(
                                    currentUserId = currentUserId,
                                    roomsState = roomsState,
                                    membersState = membersState,
                                    agencies = activeAgencies,
                                    initialCategory = discoverCategory,
                                    onOpenRoom = { navController.navigate(AppRoutes.liveRoom(it)) },
                                    onMessageMember = { member ->
                                        vm.startConversation(member, currentProfile) { convoId ->
                                            navController.navigate(AppRoutes.chatThread(convoId))
                                        }
                                    },
                                    onSendFriendRequest = { member ->
                                        vm.sendFriendRequest(member.userId, currentProfile)
                                    }
                                )
                            }

                            composable(AppRoutes.LIVE) {
                                LiveListScreen(
                                    roomsState = roomsState,
                                    onCreateRoom = { navController.navigate(AppRoutes.CREATE_ROOM) },
                                    onOpenRoom = { navController.navigate(AppRoutes.liveRoom(it)) },
                                    onJoinByCode = { code ->
                                        vm.findRoomByCodeOrId(code) { roomId ->
                                            navController.navigate(AppRoutes.liveRoom(roomId))
                                        }
                                    }
                                )
                            }

                            composable(AppRoutes.MESSAGES) {
                                MessagesScreen(
                                    currentUserId = currentUserId,
                                    conversations = conversations,
                                    friendRequests = friendRequests,
                                    notifications = notifications,
                                    initialTab = messagesInitialTab,
                                    onOpenConversation = { navController.navigate(AppRoutes.chatThread(it)) },
                                    onRespondRequest = { id, accept -> vm.respondFriendRequest(id, accept) },
                                    onMarkNotificationRead = { vm.markNotificationRead(it) }
                                )
                            }

                            composable(AppRoutes.PROFILE) {
                                ProfileScreen(
                                    profile = currentProfile,
                                    wallet = wallet,
                                    isAdmin = vm.canAccessAdmin(currentProfile),
                                    onEditProfile = { navController.navigate(AppRoutes.EDIT_PROFILE) },
                                    onOpenWallet = { navController.navigate(AppRoutes.WALLET) },
                                    onOpenGifts = { navController.navigate(AppRoutes.GIFTS) },
                                    onOpenVip = { navController.navigate(AppRoutes.VIP) },
                                    onOpenLevels = { navController.navigate(AppRoutes.LEVELS) },
                                    onOpenHostCenter = { navController.navigate(AppRoutes.HOST_CENTER) },
                                    onOpenAgencyCenter = { navController.navigate(AppRoutes.AGENCY_CENTER) },
                                    onOpenBdCenter = { navController.navigate(AppRoutes.BD_CENTER) },
                                    onOpenAdminConsole = { navController.navigate(AppRoutes.ADMIN_CONSOLE) },
                                    onOpenLeaderboards = { navController.navigate(AppRoutes.LEADERBOARDS) },
                                    onOpenDailyTasks = { navController.navigate(AppRoutes.DAILY_TASKS) },
                                    onOpenSettings = { navController.navigate(AppRoutes.SETTINGS) },
                                    onSignOut = {
                                        signOutVelora(credentialManager, scope)
                                    }
                                )
                            }

                            composable(AppRoutes.CREATE_ROOM) {
                                CreateRoomScreen(
                                    onBack = { navController.popBackStack() },
                                    onCreate = { title, desc, ann, cat, cover, seats, priv, pwd, lang, country, onErr ->
                                        vm.createLiveRoom(
                                            title, desc, ann, cat, cover, seats, priv, pwd, lang, country, currentProfile,
                                            onCreated = { roomId ->
                                                navController.popBackStack()
                                                navController.navigate(AppRoutes.liveRoom(roomId))
                                            },
                                            onError = onErr
                                        )
                                    }
                                )
                            }

                            composable(
                                route = AppRoutes.LIVE_ROOM,
                                arguments = listOf(navArgument("roomId") { type = NavType.StringType })
                            ) { entry ->
                                val roomId = entry.arguments?.getString("roomId") ?: return@composable
                                val roomVm: LiveRoomViewModel = viewModel(
                                    key = "${currentUserId}_$roomId",
                                    factory = viewModelFactory {
                                        initializer {
                                            LiveRoomViewModel(LiveRoomRepository(db), roomId, currentUserId)
                                        }
                                    }
                                )
                                LiveRoomScreen(
                                    viewModel = roomVm,
                                    currentProfile = currentProfile,
                                    gifts = gifts,
                                    wallet = wallet,
                                    blockedUsers = blockedUsers,
                                    onBack = { navController.popBackStack() },
                                    onOpenGifts = { navController.navigate(AppRoutes.GIFTS) },
                                    onOpenWallet = { navController.navigate(AppRoutes.WALLET) },
                                    soundEffects = soundEffects,
                                    onReportRoom = { id -> reportTarget = id to "ROOM" },
                                    onReportMessage = { msgId -> reportTarget = msgId to "MESSAGE" },
                                    onBlockUser = { uid, name -> vm.blockUser(uid, name) }
                                )
                            }

                            composable(
                                route = AppRoutes.CHAT_THREAD,
                                arguments = listOf(navArgument("conversationId") { type = NavType.StringType })
                            ) { entry ->
                                val convoId = entry.arguments?.getString("conversationId") ?: return@composable
                                val convo = conversations.firstOrNull { it.id == convoId }
                                ChatThreadScreen(
                                    conversation = convo,
                                    conversationId = convoId,
                                    currentUserId = currentUserId,
                                    messagingRepository = vm.messagingRepository,
                                    onBack = { navController.popBackStack() },
                                    onBlockUser = { uid, name -> vm.blockUser(uid, name) },
                                    onReportUser = { uid -> reportTarget = uid to "USER" }
                                )
                            }

                            composable(AppRoutes.EDIT_PROFILE) {
                                EditProfileScreen(
                                    profile = currentProfile,
                                    onBack = { navController.popBackStack() },
                                    onSave = { display, user, bio, country, lang ->
                                        vm.updateProfile(display, user, bio, country, lang) {
                                            navController.popBackStack()
                                        }
                                    }
                                )
                            }

                            composable(AppRoutes.WALLET) {
                                WalletScreen(
                                    wallet = wallet,
                                    coinPackages = coinPackages,
                                    transactions = transactions,
                                    purchases = myPurchases,
                                    giftsSent = giftsSent,
                                    economyStats = economyStats,
                                    billingState = billingState,
                                    billingStatusMessage = billingMessage,
                                    productDetailsMap = productDetailsMap,
                                    onPurchasePackage = { pkg ->
                                        val activity = context.findActivity()
                                        if (activity == null) {
                                            vm.showToast("Unable to open Google Play checkout right now.")
                                        } else if (pkg.playProductId.isBlank()) {
                                            vm.showToast("This package is missing a Google Play Product ID.")
                                        } else {
                                            billingManager.launchPurchase(activity, pkg.playProductId, isSubscription = false)
                                        }
                                    },
                                    onRestorePurchases = { billingManager.restorePurchases() },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(AppRoutes.GIFTS) {
                                GiftStoreScreen(gifts) { navController.popBackStack() }
                            }
                            composable(AppRoutes.VIP) {
                                VipScreen(
                                    currentTier = currentProfile?.vipTier ?: "NONE",
                                    membership = vipMembership,
                                    vipPackages = vipPackages,
                                    vipHistory = vipHistory,
                                    productDetailsMap = productDetailsMap,
                                    onSubscribePlay = { pkg ->
                                        val activity = context.findActivity()
                                        if (activity == null) {
                                            vm.showToast("Unable to open Google Play subscription flow.")
                                        } else if (pkg.playProductId.isBlank()) {
                                            vm.showToast("This VIP tier has no Google Play subscription SKU configured.")
                                        } else {
                                            billingManager.launchPurchase(activity, pkg.playProductId, isSubscription = true)
                                        }
                                    },
                                    onRedeemWithCoins = { pkg -> vm.redeemVipWithCoins(pkg.id) },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(AppRoutes.LEVELS) {
                                LevelsScreen(
                                    profile = currentProfile,
                                    levelConfigs = levelConfigs,
                                    achievements = achievements,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(AppRoutes.DAILY_TASKS) {
                                DailyTasksScreen(
                                    tasks = dailyTasks,
                                    onClaimTask = { taskId -> vm.claimDailyTask(taskId) },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(AppRoutes.LEADERBOARDS) {
                                LeaderboardsScreen(
                                    weekly = weeklyLb,
                                    monthly = monthlyLb,
                                    myStats = economyStats,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(AppRoutes.HOST_CENTER) {
                                val hostProf by vm.hostProfile.collectAsStateWithLifecycle()
                                val hostPerf by vm.hostPerformance.collectAsStateWithLifecycle()
                                val bizAnns by vm.businessAnnouncements.collectAsStateWithLifecycle()
                                HostPortalScreen(
                                    profile = currentProfile,
                                    hostProfile = hostProf,
                                    hostPerformance = hostPerf,
                                    applications = myHostApps,
                                    activeAgencies = activeAgencies,
                                    achievements = achievements,
                                    announcements = bizAnns,
                                    onBack = { navController.popBackStack() },
                                    onCreateRoom = { navController.navigate(AppRoutes.CREATE_ROOM) },
                                    onContactAgency = { ownerId, agName ->
                                        vm.startDirectChatWithUserId(ownerId, agName, currentProfile) { convoId ->
                                            navController.navigate(AppRoutes.chatThread(convoId))
                                        }
                                    },
                                    onSubmitApplication = { full, user, country, lang, age, exp, intro, avatar, cat, sched, agId, agName ->
                                        vm.submitHostApplicationFull(full, user, country, lang, age, exp, intro, avatar, cat, sched, agId, agName)
                                    }
                                )
                            }
                            composable(AppRoutes.AGENCY_CENTER) {
                                val managed by vm.managedAgencies.collectAsStateWithLifecycle()
                                val members by vm.selectedAgencyMembers.collectAsStateWithLifecycle()
                                val managers by vm.selectedAgencyManagers.collectAsStateWithLifecycle()
                                val agencyHostApps by vm.selectedAgencyHostApps.collectAsStateWithLifecycle()
                                val agencyPerf by vm.selectedAgencyPerformance.collectAsStateWithLifecycle()
                                val recruitments by vm.selectedAgencyRecruitments.collectAsStateWithLifecycle()
                                val bizAnns by vm.businessAnnouncements.collectAsStateWithLifecycle()
                                AgencyPortalScreen(
                                    profile = currentProfile,
                                    ownedAgencies = ownedAgencies,
                                    managedAgencies = managed,
                                    myApplications = myAgencyApps,
                                    members = members,
                                    managers = managers,
                                    agencyHostApps = agencyHostApps,
                                    agencyPerformance = agencyPerf,
                                    recruitmentRecords = recruitments,
                                    announcements = bizAnns,
                                    onSelectAgencyId = { vm.selectBusinessAgency(it) },
                                    onBack = { navController.popBackStack() },
                                    onSubmitAgencyApp = { n, owner, d, logo, r, c, contact, biz, decl ->
                                        vm.submitAgencyApplicationFull(n, owner, d, logo, r, c, contact, biz, decl)
                                    },
                                    onRecruitHost = { agId, uid, note -> vm.recruitAgencyHost(agId, uid, note) },
                                    onRemoveMember = { agId, uid, reason -> vm.removeAgencyMember(agId, uid, reason) },
                                    onReviewHostApp = { appId, decision, reason -> vm.reviewHostAppViaBackend(appId, decision, reason) },
                                    onAssignManager = { agId, uid -> vm.assignAgencyManager(agId, uid) },
                                    onRevokeManager = { agId, uid -> vm.revokeAgencyManager(agId, uid) },
                                    onSendAnnouncement = { agId, title, body -> vm.sendBusinessAnnouncement("AGENCY_HOSTS", agId, title, body) }
                                )
                            }
                            composable(AppRoutes.BD_CENTER) {
                                val bdProf by vm.bdProfile.collectAsStateWithLifecycle()
                                val bdAssign by vm.bdAssignments.collectAsStateWithLifecycle()
                                val bdLeads by vm.bdRecommendedApps.collectAsStateWithLifecycle()
                                val bizAnns by vm.businessAnnouncements.collectAsStateWithLifecycle()
                                BdPortalScreen(
                                    profile = currentProfile,
                                    bdProfile = bdProf,
                                    assignedAgencies = bdAgencies,
                                    assignments = bdAssign,
                                    recommendedApps = bdLeads,
                                    announcements = bizAnns,
                                    onBack = { navController.popBackStack() },
                                    onRecommendAgency = { n, owner, d, c, r, contact, biz ->
                                        vm.submitAgencyApplicationFull(n, owner, d, "", r, c, contact, biz, true, recommendedByBdId = currentUserId)
                                    },
                                    onSendAnnouncement = { agId, title, body ->
                                        vm.sendBusinessAnnouncement("BD_TO_AGENCY", agId, title, body)
                                    }
                                )
                            }
                            composable(AppRoutes.ADMIN_CONSOLE) {
                                val effectiveRole = vm.effectiveAdminRole(currentProfile)
                                val lastVerifiedMs by vm.adminSessionVerifiedAtMs.collectAsStateWithLifecycle()
                                val sessionExpired = remember(lastVerifiedMs) {
                                    AdminLogic.isSessionExpired(lastVerifiedMs, System.currentTimeMillis())
                                }
                                if (lastVerifiedMs <= 0L || sessionExpired) {
                                    AdminAuthGateScreen(
                                        effectiveRole = effectiveRole,
                                        isBootstrapAdmin = vm.isBootstrapAdmin,
                                        sessionExpired = lastVerifiedMs > 0L && sessionExpired,
                                        onBack = { navController.popBackStack() },
                                        onVerified = { vm.markAdminSessionVerified() }
                                    )
                                } else {
                                    val allUsers by vm.adminAllUsers.collectAsStateWithLifecycle()
                                    val allRoomsAdmin by vm.adminAllRooms.collectAsStateWithLifecycle()
                                    val allHostsAdmin by vm.adminAllHosts.collectAsStateWithLifecycle()
                                    val hostApps by vm.adminHostApps.collectAsStateWithLifecycle()
                                    val agencyApps by vm.adminAgencyApps.collectAsStateWithLifecycle()
                                    val allAgenciesList by vm.allAgencies.collectAsStateWithLifecycle()
                                    val allBds by vm.adminBds.collectAsStateWithLifecycle()
                                    val allBdAssign by vm.adminBdAssignments.collectAsStateWithLifecycle()
                                    val adminAllTx by vm.adminAllTransactions.collectAsStateWithLifecycle()
                                    val allGiftTxs by vm.adminAllGiftTxs.collectAsStateWithLifecycle()
                                    val adminPurchases by vm.adminPurchases.collectAsStateWithLifecycle()
                                    val adminFlags by vm.adminSuspiciousFlags.collectAsStateWithLifecycle()
                                    val extReports by vm.adminExtendedReports.collectAsStateWithLifecycle()
                                    val structuredLogs by vm.adminStructuredLogs.collectAsStateWithLifecycle()
                                    val registry by vm.adminRegistry.collectAsStateWithLifecycle()
                                    val settings by vm.platformSettings.collectAsStateWithLifecycle()
                                    val notifLogs by vm.adminNotifLogs.collectAsStateWithLifecycle()
                                    val exports by vm.adminExports.collectAsStateWithLifecycle()
                                    val adminPkgs by vm.adminCoinPackages.collectAsStateWithLifecycle()
                                    val adminGifts by vm.adminGifts.collectAsStateWithLifecycle()
                                    val adminVipPkgs by vm.adminVipPackages.collectAsStateWithLifecycle()
                                    val adminPromos by vm.adminPromoCampaigns.collectAsStateWithLifecycle()

                                    SuperAdminCommandScreen(
                                        actorUid = currentUserId,
                                        effectiveRole = effectiveRole,
                                        users = allUsers,
                                        rooms = allRoomsAdmin,
                                        hosts = allHostsAdmin,
                                        hostApps = hostApps,
                                        agencies = allAgenciesList,
                                        agencyApps = agencyApps,
                                        bds = allBds,
                                        bdAssignments = allBdAssign,
                                        walletTransactions = adminAllTx,
                                        giftTransactions = allGiftTxs,
                                        purchases = adminPurchases,
                                        suspiciousFlags = adminFlags,
                                        reports = extReports,
                                        auditLogs = structuredLogs,
                                        adminRegistry = registry,
                                        platformSettings = settings,
                                        notificationLogs = notifLogs,
                                        exportHistory = exports,
                                        coinPackages = adminPkgs,
                                        gifts = adminGifts,
                                        vipPackages = adminVipPkgs,
                                        promoCampaigns = adminPromos,
                                        onTouchSession = { vm.markAdminSessionVerified() },
                                        onLockSession = { vm.lockAdminSession() },
                                        onBack = { navController.popBackStack() },
                                        onAssignRole = { uid, r, reason -> vm.adminAssignRole(uid, r, reason) },
                                        onUserAction = { uid, act, reason -> vm.adminPerformUserAction(uid, act, reason) },
                                        onCloseRoom = { id, title -> vm.adminCloseRoom(id, title) },
                                        onUpdateReport = { id, st, notes, res -> vm.adminUpdateReport(id, st, notes, res) },
                                        onReviewHostApp = { id, dec, reason -> vm.reviewHostAppViaBackend(id, dec, reason) },
                                        onReassignHostAgency = { uid, agId, reason -> vm.adminReassignHostAgency(uid, agId, reason) },
                                        onReviewAgencyApp = { id, dec, reason -> vm.reviewAgencyAppViaBackend(id, dec, reason) },
                                        onSetAgencySuspended = { agId, susp, reason -> vm.setAgencySuspended(agId, susp, reason) },
                                        onAssignBd = { agId, bdUid -> vm.assignBdToAgency(agId, bdUid) },
                                        onUnassignBd = { agId, bdUid -> vm.adminUnassignBd(agId, bdUid) },
                                        onRegisterBd = { uid, country, contact -> vm.registerBd(uid, country, contact) },
                                        onUpdateBdStatus = { bdUid, st, reason -> vm.adminUpdateBdStatus(bdUid, st, reason) },
                                        onTransferAgencyOwner = { agId, newOwner, reason -> vm.adminTransferAgencyOwner(agId, newOwner, reason) },
                                        onReverseTransaction = { txId, reason -> vm.adminReverseTransaction(txId, reason) },
                                        onResolveFlag = { id, st -> vm.resolveSuspiciousFlag(id, st) },
                                        onBroadcastNotification = { t, b, c, a, r, ids -> vm.adminBroadcastNotification(t, b, c, a, r, ids) },
                                        onSavePlatformSettings = { vm.adminSavePlatformSettings(it) },
                                        onLogDataExport = { type, count -> vm.adminLogDataExport(type, count) },
                                        onSaveCoinPackage = { vm.saveCoinPackage(it) },
                                        onToggleCoinPackage = { id, active -> vm.toggleCoinPackage(id, active) },
                                        onSaveGift = { vm.saveGift(it) },
                                        onToggleGift = { id, active -> vm.toggleGift(id, active) },
                                        onDeleteGift = { vm.deleteGift(it) },
                                        onSaveVipPackage = { vm.saveVipPackage(it) },
                                        onSavePromo = { vm.savePromoCampaign(it) },
                                        onAdjustWallet = { uid, amt, reason, isCredit -> vm.adminAdjustWallet(uid, amt, reason, isCredit) },
                                        onTransferPromo = { uid, cid, amt, reason -> vm.adminTransferPromo(uid, cid, amt, reason) },
                                        onReconcileWallet = { vm.adminReconcileWallet(it) }
                                    )
                                }
                            }
                            composable(AppRoutes.SETTINGS) {
                                SettingsScreen(
                                    darkTheme = darkTheme,
                                    notificationsEnabled = notificationsEnabled,
                                    soundEffects = soundEffects,
                                    blockedUsers = blockedUsers,
                                    onToggleDarkTheme = { scope.launch { prefsStore.setDarkTheme(it) } },
                                    onToggleNotifications = { scope.launch { prefsStore.setNotificationsEnabled(it) } },
                                    onToggleSoundEffects = { scope.launch { prefsStore.setSoundEffects(it) } },
                                    onUnblockUser = { vm.unblockUser(it) },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }

                        // Floating frosted-glass bottom bar for compact handheld screens
                        if (!useRail && showChrome) {
                            VeloraBottomNavBar(
                                currentRoute = currentRoute,
                                onSelectTab = ::navigateTab,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    reportTarget?.let { (targetId, targetType) ->
        var selectedReason by remember { mutableStateOf(VeloraConstants.REPORT_REASONS.first()) }
        var details by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reportTarget = null },
            title = { Text("Report $targetType") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    VeloraConstants.REPORT_REASONS.forEach { reason ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedReason = reason }
                        ) {
                            RadioButton(selected = selectedReason == reason, onClick = { selectedReason = reason })
                            Text(reason, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    OutlinedTextField(
                        value = details,
                        onValueChange = { if (it.length <= 400) details = it },
                        label = { Text("Details (optional)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.submitReport(targetId, targetType, selectedReason, details)
                    reportTarget = null
                }) { Text(stringResource(R.string.action_submit)) }
            },
            dismissButton = {
                TextButton(onClick = { reportTarget = null }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}

@Composable
private fun VeloraBottomNavBar(
    currentRoute: String,
    onSelectTab: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(66.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(VeloraGlassFillStrong)
            .border(
                1.dp,
                Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.22f), VeloraGold.copy(alpha = 0.35f), Color.White.copy(alpha = 0.14f))),
                RoundedCornerShape(28.dp)
            )
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        NAV_TABS.forEach { tab ->
            val selected = currentRoute == tab.route
            val tint = if (selected) VeloraGold else Color.White.copy(alpha = 0.62f)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(20.dp))
                    .then(
                        if (selected) Modifier.background(
                            Brush.verticalGradient(listOf(VeloraGold.copy(alpha = 0.2f), VeloraRose.copy(alpha = 0.12f)))
                        ) else Modifier
                    )
                    .clickable { onSelectTab(tab.route) }
                    .testTag("nav_${tab.route}")
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Icon(
                        imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                        contentDescription = stringResource(tab.labelRes),
                        tint = tint,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = stringResource(tab.labelRes),
                        style = MaterialTheme.typography.labelSmall,
                        color = tint,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
