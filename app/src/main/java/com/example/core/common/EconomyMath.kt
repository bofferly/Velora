package com.example.core.common

import com.example.data.models.GiftTransaction
import com.example.data.models.LevelConfig
import com.example.data.models.Wallet
import com.example.data.models.WalletTransaction
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.sqrt

data class LedgerAuditResult(
    val computedBalance: Long,
    val storedBalance: Long,
    val matches: Boolean,
    val delta: Long
)

data class LevelProgress(
    val level: Long,
    val currentXp: Long,
    val currentLevelFloorXp: Long,
    val nextLevelXp: Long,
    val progressFraction: Float,
    val badgeTitle: String
)

data class EconomyStats(
    val giftsSentCount: Long,
    val giftsReceivedCount: Long,
    val coinsSpentOnGifts: Long,
    val coinsReceivedFromGifts: Long,
    val monthlyCoinsSpent: Long,
    val monthlyCoinsReceived: Long
)

/**
 * Pure domain calculations for the virtual economy so UI previews and JVM unit tests
 * share the exact same formulas as the backend ledger specification.
 */
object EconomyMath {
    const val MIN_GIFT_QUANTITY = 1
    const val MAX_GIFT_QUANTITY = 99

    fun computeGiftTotalCost(unitPrice: Long, quantity: Int): Long {
        require(unitPrice >= 0L) { "Gift price must be non-negative." }
        require(quantity in MIN_GIFT_QUANTITY..MAX_GIFT_QUANTITY) { "Quantity must be between $MIN_GIFT_QUANTITY and $MAX_GIFT_QUANTITY." }
        return Math.multiplyExact(unitPrice, quantity.toLong())
    }

    fun canAfford(coinBalance: Long, totalCost: Long): Boolean =
        totalCost >= 0L && coinBalance >= totalCost

    fun applyAtomicDebit(currentBalance: Long, amount: Long): Long {
        require(amount > 0L) { "Debit amount must be positive." }
        require(currentBalance >= amount) { "Insufficient coin balance." }
        return currentBalance - amount
    }

    fun applyAtomicCredit(currentBalance: Long, amount: Long): Long {
        require(amount > 0L) { "Credit amount must be positive." }
        return Math.addExact(currentBalance, amount)
    }

    /**
     * Reconciles a wallet's stored coinBalance against the sum of completed coin-denominated
     * ledger entries (excluding promotional bonus-only credits stored separately in bonusBalance).
     */
    fun reconcileWalletLedger(wallet: Wallet, transactions: List<WalletTransaction>): LedgerAuditResult {
        val computed = transactions
            .filter { it.status == "COMPLETED" && it.currency.equals("COINS", ignoreCase = true) }
            .sumOf { it.amount }
        val delta = wallet.coinBalance - computed
        return LedgerAuditResult(
            computedBalance = computed,
            storedBalance = wallet.coinBalance,
            matches = delta == 0L,
            delta = delta
        )
    }

    fun hasDuplicateIdempotencyKey(existingRefs: Set<String>, candidateKey: String): Boolean =
        candidateKey.isNotBlank() && candidateKey in existingRefs

    /**
     * Mirrors backend XP curve: level = floor(sqrt(xp / 250)) + 1 when no custom LevelConfig
     * rows are published, or resolves against admin-configured thresholds sorted by level.
     */
    fun computeLevelProgress(xp: Long, levelConfigs: List<LevelConfig> = emptyList()): LevelProgress {
        val safeXp = max(0L, xp)
        if (levelConfigs.isNotEmpty()) {
            val sorted = levelConfigs.sortedBy { it.level }
            val current = sorted.lastOrNull { safeXp >= it.requiredXp } ?: sorted.first()
            val next = sorted.firstOrNull { it.level > current.level }
            val floorXp = current.requiredXp
            val ceilXp = next?.requiredXp ?: (floorXp + 1000L)
            val span = max(1L, ceilXp - floorXp)
            val fraction = ((safeXp - floorXp).toFloat() / span.toFloat()).coerceIn(0f, 1f)
            return LevelProgress(
                level = current.level,
                currentXp = safeXp,
                currentLevelFloorXp = floorXp,
                nextLevelXp = ceilXp,
                progressFraction = fraction,
                badgeTitle = current.badgeTitle.ifBlank { defaultBadgeTitle(current.level) }
            )
        }
        val level = max(1L, floor(sqrt(safeXp.toDouble() / 250.0)).toLong() + 1L)
        val floorXp = (level - 1L) * (level - 1L) * 250L
        val nextXp = level * level * 250L
        val fraction = ((safeXp - floorXp).toFloat() / max(1L, nextXp - floorXp).toFloat()).coerceIn(0f, 1f)
        return LevelProgress(
            level = level,
            currentXp = safeXp,
            currentLevelFloorXp = floorXp,
            nextLevelXp = nextXp,
            progressFraction = fraction,
            badgeTitle = defaultBadgeTitle(level)
        )
    }

    fun defaultBadgeTitle(level: Long): String = when {
        level >= 50L -> "Luminary Legend"
        level >= 30L -> "Royal Maestro"
        level >= 20L -> "Velvet Icon"
        level >= 10L -> "Golden Voice"
        level >= 5L -> "Rising Star"
        else -> "Newcomer"
    }

    fun isVipActive(tier: String, expiresAtEpochMs: Long?, nowEpochMs: Long): Boolean {
        if (tier.equals("NONE", ignoreCase = true) || tier.isBlank()) return false
        return expiresAtEpochMs == null || expiresAtEpochMs > nowEpochMs
    }

    fun computeEconomyStats(
        sentGifts: List<GiftTransaction>,
        receivedGifts: List<GiftTransaction>,
        monthStartEpochMs: Long
    ): EconomyStats {
        val sentCount = sentGifts.sumOf { it.quantity }
        val receivedCount = receivedGifts.sumOf { it.quantity }
        val spentTotal = sentGifts.sumOf { it.totalCoins }
        val receivedTotal = receivedGifts.sumOf { it.totalCoins }
        val spentMonth = sentGifts
            .filter { (it.createdAt?.toDate()?.time ?: 0L) >= monthStartEpochMs }
            .sumOf { it.totalCoins }
        val receivedMonth = receivedGifts
            .filter { (it.createdAt?.toDate()?.time ?: 0L) >= monthStartEpochMs }
            .sumOf { it.totalCoins }
        return EconomyStats(
            giftsSentCount = sentCount,
            giftsReceivedCount = receivedCount,
            coinsSpentOnGifts = spentTotal,
            coinsReceivedFromGifts = receivedTotal,
            monthlyCoinsSpent = spentMonth,
            monthlyCoinsReceived = receivedMonth
        )
    }
}
