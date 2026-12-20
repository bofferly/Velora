package com.example.core.common

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class UserRole(val label: String) {
    USER("Member"),
    HOST("Host"),
    AGENCY_MEMBER("Agency Member"),
    AGENCY_OWNER("Agency Owner"),
    AGENCY_MANAGER("Agency Manager"),
    BD("Business Dev"),
    MODERATOR("Moderator"),
    ADMIN("Admin"),
    SUPER_ADMIN("Super Admin");

    val isStaff: Boolean get() = this == ADMIN || this == SUPER_ADMIN || this == MODERATOR
    val isAdminRole: Boolean get() = this == ADMIN || this == SUPER_ADMIN
    val isSuperAdmin: Boolean get() = this == SUPER_ADMIN
    val isAgencyLeadership: Boolean get() = this == AGENCY_OWNER || this == AGENCY_MANAGER
    val isBusinessRole: Boolean get() = this == HOST || this == AGENCY_MEMBER || this == AGENCY_OWNER || this == AGENCY_MANAGER || this == BD || isAdminRole

    companion object {
        fun safeParse(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: USER
    }
}

enum class VipTier(val label: String, val monthlyLabel: String, val perkSummary: String) {
    NONE("Standard", "", "Core live audio & social access"),
    SILVER("Silver VIP", "499 coins / mo", "Silver frame, priority mic queue, profile glint"),
    GOLD("Gold VIP", "1,499 coins / mo", "Gold crown frame, entrance chime, gift boost"),
    ROYAL("Royal VIP", "3,999 coins / mo", "Animated halo, exclusive gifts, stealth mode"),
    IMPERIAL("Imperial VIP", "9,999 coins / mo", "Prestige crest, global entrance banner, VIP concierge");

    companion object {
        fun safeParse(raw: String?): VipTier =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

object VeloraConstants {
    val ROOM_CATEGORIES = listOf("Music", "Lounge", "Talk", "Gaming", "Karaoke", "Poetry", "Party")
    val GIFT_CATEGORIES = listOf(
        "Popular",
        "Basic",
        "Premium",
        "Luxury",
        "Romantic",
        "Celebration",
        "Special Events"
    )
    val ANIMATION_TIERS = listOf("BASIC", "PREMIUM", "LUXURY")
    val LANGUAGES = listOf("English", "Arabic", "Spanish", "French", "Hindi", "Urdu", "Turkish")
    val COUNTRIES = listOf("Global", "UAE", "UK", "USA", "Saudi Arabia", "Egypt", "Pakistan", "India", "Germany")
    val REPORT_REASONS = listOf("Harassment or hate", "Spam or scam", "Inappropriate audio", "Impersonation", "Other")
    const val MAX_CHAT_LENGTH = 300
    const val MAX_DM_LENGTH = 1000
}
