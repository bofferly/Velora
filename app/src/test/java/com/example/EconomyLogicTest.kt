package com.example

import com.example.core.common.EconomyMath
import com.example.data.models.GiftTransaction
import com.example.data.models.LevelConfig
import com.example.data.models.Wallet
import com.example.data.models.WalletTransaction
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class EconomyLogicTest {

    @Test
    fun giftTotalCost_validBounds() {
        assertEquals(50L, EconomyMath.computeGiftTotalCost(50L, 1))
        assertEquals(2500L, EconomyMath.computeGiftTotalCost(100L, 25))
        assertEquals(99000L, EconomyMath.computeGiftTotalCost(1000L, 99))
    }

    @Test(expected = IllegalArgumentException::class)
    fun giftTotalCost_rejectsZeroQuantity() {
        EconomyMath.computeGiftTotalCost(100L, 0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun giftTotalCost_rejectsOverMaxQuantity() {
        EconomyMath.computeGiftTotalCost(100L, 100)
    }

    @Test(expected = IllegalArgumentException::class)
    fun giftTotalCost_rejectsNegativePrice() {
        EconomyMath.computeGiftTotalCost(-10L, 1)
    }

    @Test
    fun atomicDebit_preventsNegativeBalance() {
        assertEquals(700L, EconomyMath.applyAtomicDebit(1000L, 300L))
        assertTrue(EconomyMath.canAfford(500L, 500L))
        assertFalse(EconomyMath.canAfford(499L, 500L))
    }

    @Test(expected = IllegalArgumentException::class)
    fun atomicDebit_throwsWhenInsufficient() {
        EconomyMath.applyAtomicDebit(200L, 201L)
    }

    @Test
    fun atomicCredit_addsBalance() {
        assertEquals(1500L, EconomyMath.applyAtomicCredit(1000L, 500L))
    }

    @Test
    fun reconcileWalletLedger_detectsMatchAndMismatch() {
        val wallet = Wallet(userId = "u1", coinBalance = 1250L)
        val matchingLedger = listOf(
            WalletTransaction(id = "t1", amount = 1000L, currency = "COINS", status = "COMPLETED"),
            WalletTransaction(id = "t2", amount = 500L, currency = "COINS", status = "COMPLETED"),
            WalletTransaction(id = "t3", amount = -250L, currency = "COINS", status = "COMPLETED"),
            // Promo bonus and pending rows must not affect COINS balance reconciliation
            WalletTransaction(id = "t4", amount = 300L, currency = "BONUS", status = "COMPLETED"),
            WalletTransaction(id = "t5", amount = 999L, currency = "COINS", status = "PENDING")
        )
        val ok = EconomyMath.reconcileWalletLedger(wallet, matchingLedger)
        assertTrue(ok.matches)
        assertEquals(1250L, ok.computedBalance)
        assertEquals(0L, ok.delta)

        val tamperedWallet = Wallet(userId = "u1", coinBalance = 1500L)
        val bad = EconomyMath.reconcileWalletLedger(tamperedWallet, matchingLedger)
        assertFalse(bad.matches)
        assertEquals(250L, bad.delta)
    }

    @Test
    fun idempotencyKey_detectsDuplicate() {
        val seen = setOf("key-abc", "key-xyz")
        assertTrue(EconomyMath.hasDuplicateIdempotencyKey(seen, "key-abc"))
        assertFalse(EconomyMath.hasDuplicateIdempotencyKey(seen, "key-new"))
        assertFalse(EconomyMath.hasDuplicateIdempotencyKey(seen, ""))
    }

    @Test
    fun levelProgress_defaultCurveAndCustomConfigs() {
        val lv1 = EconomyMath.computeLevelProgress(0L)
        assertEquals(1L, lv1.level)
        assertEquals(0f, lv1.progressFraction, 0.001f)
        assertEquals("Newcomer", lv1.badgeTitle)

        val lv2 = EconomyMath.computeLevelProgress(250L)
        assertEquals(2L, lv2.level)
        assertEquals(1000L, lv2.nextLevelXp)

        val lv5 = EconomyMath.computeLevelProgress(4000L)
        assertEquals(5L, lv5.level)
        assertEquals("Rising Star", lv5.badgeTitle)

        val custom = listOf(
            LevelConfig(id = "l1", level = 1L, requiredXp = 0L, badgeTitle = "Initiate"),
            LevelConfig(id = "l2", level = 2L, requiredXp = 500L, badgeTitle = "Patron"),
            LevelConfig(id = "l3", level = 3L, requiredXp = 1500L, badgeTitle = "Legend")
        )
        val customMid = EconomyMath.computeLevelProgress(1000L, custom)
        assertEquals(2L, customMid.level)
        assertEquals("Patron", customMid.badgeTitle)
        assertEquals(0.5f, customMid.progressFraction, 0.001f)
    }

    @Test
    fun vipActive_respectsExpiryAndNoneTier() {
        val now = 1_700_000_000_000L
        assertFalse(EconomyMath.isVipActive("NONE", now + 10_000L, now))
        assertTrue(EconomyMath.isVipActive("ROYAL", now + 10_000L, now))
        assertFalse(EconomyMath.isVipActive("ROYAL", now - 1L, now))
        assertTrue(EconomyMath.isVipActive("GOLD", null, now))
    }

    @Test
    fun computeEconomyStats_aggregatesMonthlyAndLifetime() {
        val monthStart = 1_700_000_000_000L
        val oldTs = Timestamp(Date(monthStart - 86_400_000L))
        val newTs = Timestamp(Date(monthStart + 3_600_000L))

        val sent = listOf(
            GiftTransaction(id = "s1", quantity = 2L, totalCoins = 200L, createdAt = oldTs),
            GiftTransaction(id = "s2", quantity = 5L, totalCoins = 500L, createdAt = newTs)
        )
        val received = listOf(
            GiftTransaction(id = "r1", quantity = 1L, totalCoins = 1000L, createdAt = newTs)
        )
        val stats = EconomyMath.computeEconomyStats(sent, received, monthStart)
        assertEquals(7L, stats.giftsSentCount)
        assertEquals(1L, stats.giftsReceivedCount)
        assertEquals(700L, stats.coinsSpentOnGifts)
        assertEquals(1000L, stats.coinsReceivedFromGifts)
        assertEquals(500L, stats.monthlyCoinsSpent)
        assertEquals(1000L, stats.monthlyCoinsReceived)
    }
}
