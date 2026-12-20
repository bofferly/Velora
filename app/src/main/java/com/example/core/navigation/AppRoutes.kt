package com.example.core.navigation

object AppRoutes {
    // 5 Primary Bottom/Rail Tabs
    const val HOME = "tab_home"
    const val DISCOVER = "tab_discover"
    const val LIVE = "tab_live"
    const val MESSAGES = "tab_messages"
    const val PROFILE = "tab_profile"

    // Detail & Feature Screens
    const val CREATE_ROOM = "create_room"
    const val LIVE_ROOM = "live_room/{roomId}"
    const val CHAT_THREAD = "chat_thread/{conversationId}"
    const val EDIT_PROFILE = "edit_profile"
    const val WALLET = "wallet"
    const val GIFTS = "gifts"
    const val VIP = "vip"
    const val HOST_CENTER = "host_center"
    const val AGENCY_CENTER = "agency_center"
    const val BD_CENTER = "bd_center"
    const val ADMIN_CONSOLE = "admin_console"
    const val LEADERBOARDS = "leaderboards"
    const val DAILY_TASKS = "daily_tasks"
    const val LEVELS = "levels"
    const val SETTINGS = "settings"

    fun liveRoom(roomId: String) = "live_room/$roomId"
    fun chatThread(conversationId: String) = "chat_thread/$conversationId"

    val PRIMARY_TABS = listOf(HOME, DISCOVER, LIVE, MESSAGES, PROFILE)
}
