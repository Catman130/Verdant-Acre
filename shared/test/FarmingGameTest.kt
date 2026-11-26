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

    @Test
    fun testPlayerLevelCappingAtTierMaxLevel() {
        // Tier 0 max level is 10
        var player = Player(coins = 500, xp = 0, level = 0, tier = 0)
        assertEquals(10, player.maxLevelForTier)

        // Add massive XP
        player = player.addXp(100_000)
        assertEquals(10, player.level, "Player level should be capped at Tier 0 max level (10)")
    }

    @Test
    fun testPrestigeRequirementsAndTierLevelUp() {
        val reqsTier0 = PrestigeRequirements.forTier(0)
        assertEquals(2500L, reqsTier0.requiredGold)
        assertEquals(50, reqsTier0.requiredCropsSold)
        assertEquals(2, reqsTier0.requiredFarmSquares)
        assertEquals(10, reqsTier0.requiredPlayerLevel)

        var player = Player(coins = 1000, xp = 0, level = 10, tier = 0, totalCropsSold = 30)
        assertTrue(!reqsTier0.isMet(player, farmSquareCount = 1), "Should not meet requirements with insufficient gold, crops sold, & farm size")

        // Fulfill all requirements
        player = player.copy(coins = 3000, totalCropsSold = 60)
        assertTrue(reqsTier0.isMet(player, farmSquareCount = 2), "Should meet requirements for Tier 1")

        // Perform Tier Level Up
        val upgradedPlayer = player.levelUpTier(reqsTier0.requiredGold)
        assertEquals(1, upgradedPlayer.tier)
        assertEquals(500L, upgradedPlayer.coins)
        assertEquals(20, upgradedPlayer.maxLevelForTier)
    }

    @Test
    fun testTierBonusMultipliers() {
        val tier0Player = Player(tier = 0)
        assertEquals(1.0f, tier0Player.cropSellBonusMultiplier)
        assertEquals(1.0f, tier0Player.speedBonusMultiplier)

        val tier1Player = Player(tier = 1)
        assertEquals(1.2f, tier1Player.cropSellBonusMultiplier)
        assertEquals(1.15f, tier1Player.speedBonusMultiplier)

        val tier2Player = Player(tier = 2)
        assertEquals(1.4f, tier2Player.cropSellBonusMultiplier)
        assertEquals(1.3f, tier2Player.speedBonusMultiplier)
    }

    @Test
    fun testPartialSiloSelling() {
        var silo = Silo(maxCapacity = 50)
        silo = silo.addItem("wheat", 20)
        assertEquals(20, silo.storage["wheat"])

        // Remove partial 5 items
        silo = silo.removeItem("wheat", 5)
        assertEquals(15, silo.storage["wheat"])

        // Remove remaining 15 items
        silo = silo.removeItem("wheat", 15)
        assertEquals(null, silo.storage["wheat"])
    }

    @Test
    fun testBonusPriceCalculations() {
        val wheat = CropCatalog.getCropById("wheat")!!
        assertEquals(12, wheat.baseSellPrice)

        // Tier 0, Base price: 12
        val tier0Player = Player(tier = 0)
        val priceTier0 = (wheat.baseSellPrice * 1.0f * tier0Player.cropSellBonusMultiplier).toLong()
        assertEquals(12L, priceTier0)
        assertEquals(0L, priceTier0 - wheat.baseSellPrice)

        // Tier 1 (+20%), Base price: 12 -> 12 * 1.2 = 14
        val tier1Player = Player(tier = 1)
        val priceTier1 = (wheat.baseSellPrice * 1.0f * tier1Player.cropSellBonusMultiplier).toLong()
        assertEquals(14L, priceTier1)
        assertEquals(2L, priceTier1 - wheat.baseSellPrice)

        // Tier 1 (+20%), 2x Seasonal Bonus -> 12 * 2 * 1.2 = 28
        val priceSeasonalTier1 = (wheat.baseSellPrice * 2.0f * tier1Player.cropSellBonusMultiplier).toLong()
        assertEquals(28L, priceSeasonalTier1)
        assertEquals(16L, priceSeasonalTier1 - wheat.baseSellPrice)
    }

    @Test
    fun testBatchPlantAllAndHarvestAll() {
        val square = FarmGridConfig.createDefaultSquare(SquareDirection.CENTER)

        // Count empty crop plots in default square
        val emptyPlots = square.tiles.flatten().count { it.structure is TileStructure.CropPlot && (it.structure as TileStructure.CropPlot).crop == null }
        assertTrue(emptyPlots > 0, "Default square should have empty crop plots")

        // Plant wheat in all empty plots
        val wheat = CropCatalog.getCropById("wheat")!!
        val updatedTiles = square.tiles.map { row ->
            row.map { tile ->
                if (tile.structure is TileStructure.CropPlot && (tile.structure as TileStructure.CropPlot).crop == null) {
                    tile.copy(structure = TileStructure.CropPlot(crop = wheat, growthProgressSec = wheat.growthTimeSeconds.toFloat()))
                } else tile
            }
        }
        val plantedSquare = square.copy(tiles = updatedTiles)

        // Count ready crops
        val readyCrops = plantedSquare.tiles.flatten().count { (it.structure as? TileStructure.CropPlot)?.isReadyForHarvest == true }
        assertEquals(emptyPlots, readyCrops, "All planted crop plots should be ready for harvest")
    }
}
