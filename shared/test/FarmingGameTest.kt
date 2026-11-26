package com.example.verdantacre

import com.example.verdantacre.game.OfflineProgressManager
import com.example.verdantacre.model.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FarmingGameTest {

    @Test
    fun testUnlockLevelFormula() {
        // Base Tier (Tier 0)
        assertEquals(0, CropCatalog.getUnlockLevel(0, 0))
        assertEquals(2, CropCatalog.getUnlockLevel(0, 1))
        assertEquals(4, CropCatalog.getUnlockLevel(0, 2))
        assertEquals(6, CropCatalog.getUnlockLevel(0, 3))
        assertEquals(8, CropCatalog.getUnlockLevel(0, 4))
        assertEquals(10, CropCatalog.getUnlockLevel(0, 5))

        // Tier 1
        assertEquals(10, CropCatalog.getUnlockLevel(1, 0))
        assertEquals(12, CropCatalog.getUnlockLevel(1, 1))
        assertEquals(14, CropCatalog.getUnlockLevel(1, 2))
        assertEquals(16, CropCatalog.getUnlockLevel(1, 3))
        assertEquals(18, CropCatalog.getUnlockLevel(1, 4))
        assertEquals(20, CropCatalog.getUnlockLevel(1, 5))

        // Verify Crop Catalog items match requirements
        val baseCrops = CropCatalog.getCropsForTier(0)
        assertEquals(6, baseCrops.size)
        assertEquals(listOf(0, 2, 4, 6, 8, 10), baseCrops.map { it.unlockLevel })

        val tier1Crops = CropCatalog.getCropsForTier(1)
        assertEquals(6, tier1Crops.size)
        assertEquals(listOf(10, 12, 14, 16, 18, 20), tier1Crops.map { it.unlockLevel })
    }

    @Test
    fun testSeasonDurationAndBonusCrops() {
        assertEquals(300, SeasonConfig.SEASON_DURATION_SECONDS)

        val rolledBonus = SeasonConfig.rollSeasonalBonusCrops(CropCatalog.ALL_CROPS)
        assertTrue(rolledBonus.size <= 4)
    }

    @Test
    fun testSiloStorageAndUpgrades() {
        var silo = Silo(level = 1, maxCapacity = 50)
        assertEquals(50, silo.maxCapacity)

        silo = silo.addItem("wheat", 30)
        assertEquals(30, silo.totalItems)
        assertEquals(20, silo.remainingCapacity)

        silo = silo.upgrade()
        assertEquals(2, silo.level)
        assertEquals(100, silo.maxCapacity)
    }

    @Test
    fun testPlayerLeveling() {
        var player = Player(coins = 100, xp = 0, level = 0)
        assertEquals(100L, player.xpForNextLevel)

        player = player.addXp(120)
        assertEquals(1, player.level)
        assertEquals(20L, player.xp)
    }

    @Test
    fun testOfflineSimulation() {
        val squares = listOf(FarmGridConfig.createDefaultSquare(SquareDirection.CENTER))
        val initialSilo = Silo()

        // Simulate 600 seconds (10 minutes = 2 seasons passed)
        val result = OfflineProgressManager.processOfflineTime(
            initialSquares = squares,
            initialSeason = Season.SPRING,
            initialSeasonTimerSec = 300,
            initialBonusCrops = emptySet(),
            initialSilo = initialSilo,
            elapsedSeconds = 600
        )

        assertEquals(600, result.elapsedSeconds)
        assertEquals(2, result.seasonsPassed)
    }
}
