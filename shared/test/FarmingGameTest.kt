package com.example.verdantacre

import com.example.verdantacre.game.BuildingType
import com.example.verdantacre.game.GameState
import com.example.verdantacre.game.GameViewModel
import com.example.verdantacre.game.LocalSaveBackupManager
import com.example.verdantacre.game.OfflineProgressManager
import com.example.verdantacre.model.*
import com.example.verdantacre.ui.CropVisualRegistry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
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
    fun testBlankStarterFarmAndStartingBudget() {
        val starterState = LocalSaveBackupManager.createDefaultInitialState()
        assertEquals(FarmGridConfig.INITIAL_SIZE, starterState.farmGrid.size)
        assertEquals(0, starterState.farmGrid.expansionLevel)
        assertEquals(25, starterState.farmGrid.totalTiles)
        assertTrue(starterState.farmGrid.allTiles().all { it.structure is TileStructure.Empty })
        assertEquals(0, starterState.farmGrid.totalSiloCapacity())
        assertEquals(0, starterState.silo.maxCapacity)
        assertEquals(FarmGridConfig.STARTING_COINS, starterState.player.coins)

        // Starter coins should buy 1 Silo, 4 Crop Plots, 1 Sprinkler, 2 Animal Pens,
        // plus 2 Chickens and 4 Wheat seeds with spare coins left over
        val wheat = CropCatalog.getCropById("wheat")!!
        val chicken = AnimalCatalog.getAnimalById("chicken")!!
        assertEquals(5L, wheat.seedCost)
        assertEquals(75L, chicken.buyCost)

        val starterBuildCost = BuildingType.SILO.cost +
                (4 * BuildingType.CROP_PLOT.cost) +
                BuildingType.SPRINKLER.cost +
                (2 * BuildingType.ANIMAL_PEN.cost)
        val starterItemsCost = (2 * chicken.buyCost) + (4 * wheat.seedCost)
        val totalStarterPlanCost = starterBuildCost + starterItemsCost

        assertEquals(1200L, starterBuildCost)
        assertEquals(170L, starterItemsCost)
        assertTrue(
            starterState.player.coins > totalStarterPlanCost,
            "Starting coins (${starterState.player.coins}) should exceed starter setup cost ($totalStarterPlanCost)"
        )
    }

    @Test
    fun testSiloStorageAndPlaceableSiloLevels() {
        // 3 total Silo upgrade levels: Lv 1 (50), Lv 2 (100), Lv 3 (150)
        val lv1 = TileStructure.SiloBuilding(level = 1)
        assertEquals(50, lv1.capacity)
        assertEquals(350L, lv1.upgradeCost)
        assertFalse(lv1.isMaxLevel)

        val lv2 = TileStructure.SiloBuilding(level = 2)
        assertEquals(100, lv2.capacity)
        assertEquals(700L, lv2.upgradeCost)
        assertFalse(lv2.isMaxLevel)

        val lv3 = TileStructure.SiloBuilding(level = 3)
        assertEquals(150, lv3.capacity)
        assertNull(lv3.upgradeCost)
        assertTrue(lv3.isMaxLevel)

        // Multiple placed silos sum their capacities
        var grid = FarmGridConfig.createBlankFarm()
        grid = grid.updateTile(0, 0) { it.copy(structure = lv1) }
        grid = grid.updateTile(1, 0) { it.copy(structure = lv2) }
        assertEquals(150, grid.totalSiloCapacity())
        assertEquals(2, grid.siloTiles().size)

        var silo = Silo(maxCapacity = grid.totalSiloCapacity())
        silo = silo.addItem("wheat", 30)
        assertEquals(30, silo.totalItems)
        assertEquals(120, silo.remainingCapacity)

        // Upgrading silo 1 to Lv 3 increases total capacity by +100 (50 -> 150)
        grid = grid.updateTile(0, 0) { it.copy(structure = lv3) }
        silo = silo.withCapacity(grid.totalSiloCapacity())
        assertEquals(250, silo.maxCapacity)
        assertEquals(220, silo.remainingCapacity)
    }

    @Test
    fun testOmnidirectionalFarmExpansion() {
        val wheat = CropCatalog.getCropById("wheat")!!
        val chicken = AnimalCatalog.getAnimalById("chicken")!!

        var grid = FarmGridConfig.createBlankFarm()
            .updateTile(0, 0) { it.copy(structure = TileStructure.SiloBuilding(level = 2)) }
            .updateTile(2, 2) { it.copy(structure = TileStructure.CropPlot(crop = wheat, growthProgressSec = 3.5f)) }
            .updateTile(4, 4) { it.copy(structure = TileStructure.AnimalPen(animal = chicken, produceProgressSec = 4.0f)) }

        assertEquals(5, grid.size)
        assertEquals(0, grid.expansionLevel)
        assertEquals(500L, grid.nextExpansionCost)

        // Expand 5x5 -> 7x7: every existing tile shifts (x, y) -> (x + 1, y + 1)
        grid = grid.expand()
        assertEquals(7, grid.size)
        assertEquals(1, grid.expansionLevel)
        assertEquals(1000L, grid.nextExpansionCost)

        assertEquals(TileStructure.SiloBuilding(level = 2), grid.getTile(1, 1)?.structure)
        val shiftedCrop = grid.getTile(3, 3)?.structure as TileStructure.CropPlot
        assertEquals("wheat", shiftedCrop.crop?.id)
        assertEquals(3.5f, shiftedCrop.growthProgressSec)
        val shiftedPen = grid.getTile(5, 5)?.structure as TileStructure.AnimalPen
        assertEquals("chicken", shiftedPen.animal?.id)
        assertEquals(4.0f, shiftedPen.produceProgressSec)

        // Outer ring in all 4 directions should be Empty
        for (i in 0 until grid.size) {
            assertEquals(TileStructure.Empty, grid.getTile(i, 0)?.structure)
            assertEquals(TileStructure.Empty, grid.getTile(i, grid.size - 1)?.structure)
            assertEquals(TileStructure.Empty, grid.getTile(0, i)?.structure)
            assertEquals(TileStructure.Empty, grid.getTile(grid.size - 1, i)?.structure)
        }

        // Expand up to MAX_EXPANSION_LEVEL (5 -> 15x15) and verify cap
        repeat(10) { grid = grid.expand() }
        assertEquals(FarmGridConfig.MAX_EXPANSION_LEVEL, grid.expansionLevel)
        assertEquals(15, grid.size)
        assertFalse(grid.canExpand)
    }

    @Test
    fun testMoveAndSwapTilesPreservesStateAndRefreshesWatering() {
        val wheat = CropCatalog.getCropById("wheat")!!
        val chicken = AnimalCatalog.getAnimalById("chicken")!!

        var grid = FarmGridConfig.createBlankFarm()
            .updateTile(1, 1) { it.copy(structure = TileStructure.Sprinkler(range = 1)) }
            .updateTile(1, 2) { it.copy(structure = TileStructure.CropPlot(crop = wheat, growthProgressSec = 2.5f)) }
            .updateTile(4, 4) { it.copy(structure = TileStructure.AnimalPen(animal = chicken, produceProgressSec = 7.0f)) }

        grid = FarmGridConfig.refreshWateredState(grid)
        assertTrue((grid.getTile(1, 2)?.structure as TileStructure.CropPlot).isWatered)

        // Move crop plot out of sprinkler range to empty tile (4, 0)
        grid = FarmGridConfig.refreshWateredState(grid.swapTiles(1, 2, 4, 0))
        assertEquals(TileStructure.Empty, grid.getTile(1, 2)?.structure)
        val movedCrop = grid.getTile(4, 0)?.structure as TileStructure.CropPlot
        assertEquals("wheat", movedCrop.crop?.id)
        assertEquals(2.5f, movedCrop.growthProgressSec)
        assertFalse(movedCrop.isWatered, "Crop moved away from sprinkler should no longer be watered")

        // Swap moved crop plot with occupied animal pen at (4, 4), then move sprinkler next to (4, 4)
        grid = FarmGridConfig.refreshWateredState(grid.swapTiles(4, 0, 4, 4))
        val swappedPen = grid.getTile(4, 0)?.structure as TileStructure.AnimalPen
        assertEquals("chicken", swappedPen.animal?.id)
        assertEquals(7.0f, swappedPen.produceProgressSec)
        val swappedCrop = grid.getTile(4, 4)?.structure as TileStructure.CropPlot
        assertEquals("wheat", swappedCrop.crop?.id)
        assertEquals(2.5f, swappedCrop.growthProgressSec)

        // Move sprinkler next to (4, 4) -> crop becomes watered again
        grid = FarmGridConfig.refreshWateredState(grid.swapTiles(1, 1, 3, 4))
        assertTrue((grid.getTile(4, 4)?.structure as TileStructure.CropPlot).isWatered)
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
        val wheat = CropCatalog.getCropById("wheat")!!
        val grid = FarmGridConfig.createBlankFarm()
            .updateTile(1, 1) { it.copy(structure = TileStructure.CropPlot(crop = wheat, growthProgressSec = 0f)) }
        val initialSilo = Silo(maxCapacity = 50)

        // Simulate 600 seconds (10 minutes = 2 seasons passed)
        val result = OfflineProgressManager.processOfflineTime(
            initialFarmGrid = grid,
            initialSeason = Season.SPRING,
            initialSeasonTimerSec = 300,
            initialBonusCrops = emptySet(),
            initialSilo = initialSilo,
            elapsedSeconds = 600
        )

        assertEquals(600, result.elapsedSeconds)
        assertEquals(2, result.seasonsPassed)
        val grownCrop = result.finalFarmGrid.getTile(1, 1)?.structure as TileStructure.CropPlot
        assertTrue(grownCrop.isReadyForHarvest)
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
        assertEquals(0, reqsTier0.requiredCropTier)
        assertEquals(1, reqsTier0.requiredExpansionLevel)
        assertEquals(7, reqsTier0.requiredFarmSize)
        assertEquals(10, reqsTier0.requiredPlayerLevel)

        var player = Player(coins = 1000, xp = 0, level = 10, tier = 0, totalCropsSold = 30, currentTierCropsSold = 30)
        assertFalse(
            reqsTier0.isMet(player, farmExpansionLevel = 0),
            "Should not meet requirements with insufficient gold, crops sold, & farm expansion"
        )

        // Selling a Tier 1 crop while in Tier 0 should not count toward Tier 0's current-tier requirement
        player = player.incrementCropsSold(count = 25, cropTier = 1)
        assertEquals(55, player.totalCropsSold)
        assertEquals(30, player.currentTierCropsSold)

        // Selling Tier 0 crops counts toward Tier 0 -> Tier 1
        player = player.incrementCropsSold(count = 20, cropTier = 0).copy(coins = 3000)
        assertEquals(50, player.currentTierCropsSold)
        assertTrue(reqsTier0.isMet(player, farmExpansionLevel = 1), "Should meet requirements for Tier 1")

        // Perform Tier Level Up: currentTierCropsSold resets to 0
        var upgradedPlayer = player.levelUpTier(reqsTier0.requiredGold)
        assertEquals(1, upgradedPlayer.tier)
        assertEquals(500L, upgradedPlayer.coins)
        assertEquals(20, upgradedPlayer.maxLevelForTier)
        assertEquals(0, upgradedPlayer.currentTierCropsSold)
        assertEquals(75, upgradedPlayer.totalCropsSold)

        // Tier 1 -> Tier 2 requires 100 Tier 1 crops sold (more each tier, only current tier counts)
        val reqsTier1 = PrestigeRequirements.forTier(1)
        assertEquals(100, reqsTier1.requiredCropsSold)
        assertEquals(1, reqsTier1.requiredCropTier)

        // Selling Tier 0 crops in Tier 1 does NOT progress Tier 1 requirement
        upgradedPlayer = upgradedPlayer.incrementCropsSold(count = 100, cropTier = 0)
        assertEquals(0, upgradedPlayer.currentTierCropsSold)

        // Selling Tier 1 crops DOES progress Tier 1 requirement
        upgradedPlayer = upgradedPlayer.incrementCropsSold(count = 100, cropTier = 1)
            .copy(coins = 6000, level = 20)
        assertEquals(100, upgradedPlayer.currentTierCropsSold)
        assertTrue(reqsTier1.isMet(upgradedPlayer, farmExpansionLevel = 2))

        // Higher tiers require even more current-tier crops and clamp crop tier at MAX_CROP_TIER
        assertEquals(150, PrestigeRequirements.forTier(2).requiredCropsSold)
        assertEquals(2, PrestigeRequirements.forTier(2).requiredCropTier)
        assertEquals(200, PrestigeRequirements.forTier(3).requiredCropsSold)
        assertEquals(3, PrestigeRequirements.forTier(3).requiredCropTier)
        assertEquals(250, PrestigeRequirements.forTier(4).requiredCropsSold)
        assertEquals(CropCatalog.MAX_CROP_TIER, PrestigeRequirements.forTier(4).requiredCropTier)
    }

    @Test
    fun testBuildMenuExcludesMoveTileAction() {
        assertFalse(BuildingType.entries.any { it.name == "MOVE" })
        assertTrue(BuildingType.entries.contains(BuildingType.SILO))
        assertTrue(BuildingType.entries.contains(BuildingType.FARM_EXPANSION))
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
        assertNull(silo.storage["wheat"])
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
        var grid = FarmGridConfig.createBlankFarm()
            .updateTile(0, 0) { it.copy(structure = TileStructure.CropPlot()) }
            .updateTile(0, 1) { it.copy(structure = TileStructure.CropPlot()) }
            .updateTile(1, 0) { it.copy(structure = TileStructure.CropPlot()) }
            .updateTile(1, 1) { it.copy(structure = TileStructure.CropPlot()) }

        val emptyPlots = grid.allTiles().count { (it.structure as? TileStructure.CropPlot)?.crop == null && it.structure is TileStructure.CropPlot }
        assertEquals(4, emptyPlots)

        // Plant wheat in all empty plots
        val wheat = CropCatalog.getCropById("wheat")!!
        val updatedTiles = grid.tiles.map { row ->
            row.map { tile ->
                val struct = tile.structure
                if (struct is TileStructure.CropPlot && struct.crop == null) {
                    tile.copy(structure = TileStructure.CropPlot(crop = wheat, growthProgressSec = wheat.growthTimeSeconds.toFloat()))
                } else tile
            }
        }
        grid = grid.copy(tiles = updatedTiles)

        // Count ready crops
        val readyCrops = grid.allTiles().count { (it.structure as? TileStructure.CropPlot)?.isReadyForHarvest == true }
        assertEquals(4, readyCrops, "All planted crop plots should be ready for harvest")
    }

    @Test
    fun testDemolitionRefunds() {
        assertEquals(25L, FarmGridConfig.getDemolishRefund(TileStructure.CropPlot()))
        assertEquals(75L, FarmGridConfig.getDemolishRefund(TileStructure.AnimalPen()))
        assertEquals(150L, FarmGridConfig.getDemolishRefund(TileStructure.Sprinkler()))
        assertEquals(200L, FarmGridConfig.getDemolishRefund(TileStructure.SiloBuilding(level = 1)))
        assertEquals(375L, FarmGridConfig.getDemolishRefund(TileStructure.SiloBuilding(level = 2)))
        assertEquals(725L, FarmGridConfig.getDemolishRefund(TileStructure.SiloBuilding(level = 3)))
        assertEquals(0L, FarmGridConfig.getDemolishRefund(TileStructure.Empty))
    }

    @Test
    fun testLocalSaveBackupExportAndImport() {
        val grid = FarmGridConfig.createBlankFarm()
            .updateTile(2, 2) { it.copy(structure = TileStructure.SiloBuilding(level = 2)) }
        val originalState = GameState(
            player = Player(
                coins = 3500,
                xp = 400,
                level = 5,
                tier = 1,
                totalCropsSold = 80,
                currentTierCropsSold = 25
            ),
            farmGrid = grid,
            season = Season.SUMMER,
            silo = Silo(maxCapacity = grid.totalSiloCapacity(), storage = mapOf("wheat" to 30, "corn" to 12))
        )

        // Export backup payload
        val payload = LocalSaveBackupManager.exportBackupPayload(originalState)
        assertTrue(payload.startsWith("VERDANT_ACRE_BACKUP_V3"), "Payload should start with V3 backup header")
        assertTrue(payload.contains("TIER_CROPS_SOLD:25"))

        // Import backup payload
        val importResult = LocalSaveBackupManager.importSaveFromPayload(payload)
        assertTrue(importResult.isSuccess, "Importing valid payload should succeed")

        val restoredState = importResult.getOrThrow()
        assertEquals(3500L, restoredState.player.coins)
        assertEquals(400L, restoredState.player.xp)
        assertEquals(5, restoredState.player.level)
        assertEquals(1, restoredState.player.tier)
        assertEquals(80, restoredState.player.totalCropsSold)
        assertEquals(25, restoredState.player.currentTierCropsSold)
        assertEquals(Season.SUMMER, restoredState.season)
        assertEquals(100, restoredState.silo.maxCapacity)
        assertEquals(30, restoredState.silo.storage["wheat"])
        assertEquals(12, restoredState.silo.storage["corn"])
    }

    @Test
    fun testLocalSaveBackupFilePersistence() {
        val previousBackup = readStorage("farm_backup")
        try {
            val grid = FarmGridConfig.createBlankFarm()
                .updateTile(0, 0) { it.copy(structure = TileStructure.SiloBuilding(level = 3)) }
            val originalState = GameState(
                player = Player(coins = 90_000, level = 20, tier = 2),
                farmGrid = grid,
                season = Season.AUTUMN,
                silo = Silo(maxCapacity = grid.totalSiloCapacity(), storage = mapOf("pumpkin" to 50))
            )

            // Export save to file
            LocalSaveBackupManager.exportSaveToFile(originalState)

            // Import save from file
            val fileResult = LocalSaveBackupManager.importSaveFromFile()
            assertTrue(fileResult.isSuccess, "Importing from saved file should succeed")

            val restoredState = fileResult.getOrThrow()
            assertEquals(90_000L, restoredState.player.coins)
            assertEquals(20, restoredState.player.level)
            assertEquals(2, restoredState.player.tier)
            assertEquals(Season.AUTUMN, restoredState.season)
            assertEquals(150, restoredState.silo.maxCapacity)
            assertEquals(50, restoredState.silo.storage["pumpkin"])
        } finally {
            writeStorage("farm_backup", previousBackup ?: "")
        }
    }

    @Test
    fun testBackupPreservesExpandedFarmCropsSilosAndAnimals() {
        val wheat = CropCatalog.getCropById("wheat")!!
        val carrot = CropCatalog.getCropById("carrot")!!
        val pumpkin = CropCatalog.getCropById("pumpkin")!!
        val chicken = AnimalCatalog.getAnimalById("chicken")!!

        // Expanded 7x7 farm with multiple silos, sprinkler, planted crops, and animal pen
        val grid = FarmGridConfig.refreshWateredState(
            FarmGridConfig.createBlankFarm()
                .expand()
                .updateTile(0, 1) { it.copy(structure = TileStructure.Sprinkler(range = 1)) }
                .updateTile(1, 1) { it.copy(structure = TileStructure.CropPlot(crop = wheat, growthProgressSec = 3.5f)) }
                .updateTile(1, 3) { it.copy(structure = TileStructure.CropPlot(crop = carrot, growthProgressSec = carrot.growthTimeSeconds.toFloat())) }
                .updateTile(2, 1) { it.copy(structure = TileStructure.CropPlot()) }
                .updateTile(0, 0) { it.copy(structure = TileStructure.AnimalPen(animal = chicken, produceProgressSec = 6.25f)) }
                .updateTile(3, 3) { it.copy(structure = TileStructure.SiloBuilding(level = 2)) }
                .updateTile(6, 6) { it.copy(structure = TileStructure.SiloBuilding(level = 3)) }
                .updateTile(5, 6) { it.copy(structure = TileStructure.CropPlot(crop = pumpkin, growthProgressSec = 42.0f)) }
        )

        val originalState = GameState(
            player = Player(coins = 1200, xp = 50, level = 10, tier = 0),
            farmGrid = grid,
            silo = Silo(maxCapacity = grid.totalSiloCapacity(), storage = mapOf("wheat" to 10))
        )

        val payload = LocalSaveBackupManager.exportBackupPayload(originalState)
        assertTrue(payload.contains("FARM_SIZE:7"))
        assertTrue(payload.contains("FARM_EXPANSION:1"))
        assertTrue(payload.contains("FARM_TILES:"))

        val restored = LocalSaveBackupManager.importSaveFromPayload(payload).getOrThrow()
        assertEquals(7, restored.farmGrid.size)
        assertEquals(1, restored.farmGrid.expansionLevel)
        assertEquals(250, restored.silo.maxCapacity) // Lv 2 (100) + Lv 3 (150)

        val wheatPlot = restored.farmGrid.getTile(1, 1)?.structure as TileStructure.CropPlot
        assertEquals("wheat", wheatPlot.crop?.id)
        assertEquals(3.5f, wheatPlot.growthProgressSec)
        assertTrue(wheatPlot.isWatered)
        assertFalse(wheatPlot.isReadyForHarvest)

        val carrotPlot = restored.farmGrid.getTile(1, 3)?.structure as TileStructure.CropPlot
        assertEquals("carrot", carrotPlot.crop?.id)
        assertEquals(carrot.growthTimeSeconds.toFloat(), carrotPlot.growthProgressSec)
        assertFalse(carrotPlot.isWatered)
        assertTrue(carrotPlot.isReadyForHarvest)

        val emptyPlot = restored.farmGrid.getTile(2, 1)?.structure as TileStructure.CropPlot
        assertNull(emptyPlot.crop)

        assertEquals(TileStructure.Sprinkler(range = 1), restored.farmGrid.getTile(0, 1)?.structure)
        assertEquals(TileStructure.SiloBuilding(level = 2), restored.farmGrid.getTile(3, 3)?.structure)
        assertEquals(TileStructure.SiloBuilding(level = 3), restored.farmGrid.getTile(6, 6)?.structure)

        val animalPen = restored.farmGrid.getTile(0, 0)?.structure as TileStructure.AnimalPen
        assertEquals("chicken", animalPen.animal?.id)
        assertEquals(6.25f, animalPen.produceProgressSec)

        val pumpkinPlot = restored.farmGrid.getTile(5, 6)?.structure as TileStructure.CropPlot
        assertEquals("pumpkin", pumpkinPlot.crop?.id)
        assertEquals(42.0f, pumpkinPlot.growthProgressSec)
        assertFalse(pumpkinPlot.isWatered)
    }

    @Test
    fun testBackupBackwardCompatibilityAndClamping() {
        // Legacy V1 payload without FARM_TILES: restores center silo for stored items
        val legacyV1Payload = """
            VERDANT_ACRE_BACKUP_V1
            COINS:750
            XP:10
            LEVEL:1
            TIER:0
            CROPS_SOLD:5
            SEASON:WINTER
            SILO_LEVEL:2
            SILO_MAX:100
            SILO_STORAGE:wheat:4
            TIMESTAMP:1700000000000
        """.trimIndent()

        val legacyRestored = LocalSaveBackupManager.importSaveFromPayload(legacyV1Payload).getOrThrow()
        assertEquals(750L, legacyRestored.player.coins)
        assertEquals(5, legacyRestored.farmGrid.size)
        assertEquals(TileStructure.SiloBuilding(level = 2), legacyRestored.farmGrid.getTile(2, 2)?.structure)
        assertEquals(100, legacyRestored.silo.maxCapacity)
        assertEquals(4, legacyRestored.silo.storage["wheat"])

        // Legacy V2 payload with out-of-range growth progress and unknown crop ID
        val edgePayload = """
            VERDANT_ACRE_BACKUP_V2
            COINS:500
            FARM_SQUARES:CENTER
            FARM_TILES:0,0,1,SPRINKLER,1;0,1,1,CROP,wheat,999.0,1;0,1,2,CROP,wheat,-5.0,0;0,1,3,CROP,nonexistent_crop,3.0,0
        """.trimIndent()

        val edgeRestored = LocalSaveBackupManager.importSaveFromPayload(edgePayload).getOrThrow()
        val wheat = CropCatalog.getCropById("wheat")!!
        val clampedHigh = edgeRestored.farmGrid.getTile(1, 1)?.structure as TileStructure.CropPlot
        assertEquals(wheat.growthTimeSeconds.toFloat(), clampedHigh.growthProgressSec)
        assertTrue(clampedHigh.isWatered)

        val clampedLow = edgeRestored.farmGrid.getTile(1, 2)?.structure as TileStructure.CropPlot
        assertEquals(0f, clampedLow.growthProgressSec)

        val unknownCropPlot = edgeRestored.farmGrid.getTile(1, 3)?.structure as TileStructure.CropPlot
        assertNull(unknownCropPlot.crop)
    }

    @Test
    fun testAutoSaveRoundTripAndSeasonState() {
        val previousAutoSave = readStorage("autosave")
        try {
            val wheat = CropCatalog.getCropById("wheat")!!
            val grid = FarmGridConfig.createBlankFarm()
                .updateTile(1, 1) { it.copy(structure = TileStructure.SiloBuilding(level = 2)) }
                .updateTile(2, 2) { it.copy(structure = TileStructure.CropPlot(crop = wheat, growthProgressSec = 2.0f)) }

            val state = GameState(
                player = Player(coins = 888, xp = 35, level = 2, tier = 0),
                farmGrid = grid,
                season = Season.WINTER,
                seasonTimerSeconds = 142,
                seasonalBonusCrops = setOf("wheat", "carrot"),
                silo = Silo(maxCapacity = grid.totalSiloCapacity(), storage = mapOf("wheat" to 7))
            )

            LocalSaveBackupManager.saveAutoSave(state, timestampMillis = 1_750_000_000_000L)

            val loaded = LocalSaveBackupManager.loadAutoSave().getOrThrow()
            assertEquals(888L, loaded.player.coins)
            assertEquals(Season.WINTER, loaded.season)
            assertEquals(142, loaded.seasonTimerSeconds)
            assertEquals(setOf("wheat", "carrot"), loaded.seasonalBonusCrops)
            assertEquals(100, loaded.silo.maxCapacity)
            assertEquals(7, loaded.silo.storage["wheat"])
            assertEquals(TileStructure.SiloBuilding(level = 2), loaded.farmGrid.getTile(1, 1)?.structure)
            val cropPlot = loaded.farmGrid.getTile(2, 2)?.structure as TileStructure.CropPlot
            assertEquals("wheat", cropPlot.crop?.id)
            assertEquals(2.0f, cropPlot.growthProgressSec)
            assertNull(loaded.toastMessage, "Silent autosave restore should not show a toast")
        } finally {
            writeStorage("autosave", previousAutoSave ?: "")
        }
    }

    @Test
    fun testViewModelAutoSavesAndRestoresAcrossRestart() {
        val previousAutoSave = readStorage("autosave")
        try {
            writeStorage("autosave", "")

            // Session 1: Build a Silo, Crop Plot, and plant Wheat
            val vm1 = GameViewModel(autoLoad = true, startLoop = false)
            assertEquals(FarmGridConfig.STARTING_COINS, vm1.uiState.value.player.coins)

            vm1.enterPlacementMode(PlacementSelection.Build(BuildingType.SILO))
            vm1.onTileClick(vm1.uiState.value.farmGrid.getTile(0, 0)!!)
            vm1.enterPlacementMode(PlacementSelection.Build(BuildingType.CROP_PLOT))
            vm1.onTileClick(vm1.uiState.value.farmGrid.getTile(1, 1)!!)
            val wheat = CropCatalog.getCropById("wheat")!!
            vm1.enterPlacementMode(PlacementSelection.PlantCrop(wheat))
            vm1.onTileClick(vm1.uiState.value.farmGrid.getTile(1, 1)!!)

            val expectedCoins = FarmGridConfig.STARTING_COINS - BuildingType.SILO.cost - BuildingType.CROP_PLOT.cost - wheat.seedCost
            assertEquals(expectedCoins, vm1.uiState.value.player.coins)

            // Simulate full app close & relaunch with a brand new GameViewModel
            val vm2 = GameViewModel(autoLoad = true, startLoop = false)
            assertEquals(expectedCoins, vm2.uiState.value.player.coins)
            assertEquals(50, vm2.uiState.value.silo.maxCapacity)
            assertEquals(TileStructure.SiloBuilding(level = 1), vm2.uiState.value.farmGrid.getTile(0, 0)?.structure)
            val restoredPlot = vm2.uiState.value.farmGrid.getTile(1, 1)?.structure as TileStructure.CropPlot
            assertEquals("wheat", restoredPlot.crop?.id)

            // Resetting local farm persists the reset across restart
            vm2.confirmResetLocalFarm()
            val vm3 = GameViewModel(autoLoad = true, startLoop = false)
            assertEquals(FarmGridConfig.STARTING_COINS, vm3.uiState.value.player.coins)
            assertTrue(vm3.uiState.value.farmGrid.allTiles().all { it.structure is TileStructure.Empty })
            assertEquals(0, vm3.uiState.value.silo.maxCapacity)
        } finally {
            writeStorage("autosave", previousAutoSave ?: "")
        }
    }

    @Test
    fun testAllCropsHaveDedicatedVisualArtwork() {
        assertEquals(24, CropCatalog.ALL_CROPS.size)
        for (crop in CropCatalog.ALL_CROPS) {
            assertTrue(
                CropVisualRegistry.hasVisual(crop.id),
                "Expected dedicated growing/ripe visual for crop '${crop.id}'"
            )
        }
    }

    @Test
    fun testCropAndAnimalPickerStayOpenWhenEmptyTargetsRemain() {
        val vm = GameViewModel(autoLoad = false, startLoop = false)

        // Build 2 crop plots and 2 animal pens
        vm.enterPlacementMode(PlacementSelection.Build(BuildingType.CROP_PLOT))
        vm.onTileClick(vm.uiState.value.farmGrid.getTile(0, 0)!!)
        vm.onTileClick(vm.uiState.value.farmGrid.getTile(0, 1)!!)
        vm.enterPlacementMode(PlacementSelection.Build(BuildingType.ANIMAL_PEN))
        vm.onTileClick(vm.uiState.value.farmGrid.getTile(1, 0)!!)
        vm.onTileClick(vm.uiState.value.farmGrid.getTile(1, 1)!!)
        vm.cancelPlacementMode()

        // Open plant picker and enter placement mode -> closes picker
        vm.openPlantPicker()
        assertTrue(vm.uiState.value.isPlantPickerOpen)
        val wheat = CropCatalog.getCropById("wheat")!!
        vm.enterPlacementMode(PlacementSelection.PlantCrop(wheat))
        assertFalse(vm.uiState.value.isPlantPickerOpen)

        // Open plant picker and plant all when all plots can be filled -> closes picker
        vm.openPlantPicker()
        vm.plantAllCrops(wheat)
        assertEquals(0, vm.getEmptyCropPlotsCount())
        assertFalse(vm.uiState.value.isPlantPickerOpen)

        // Open animal picker and enter placement mode -> closes picker
        vm.openAnimalPicker()
        assertTrue(vm.uiState.value.isAnimalPickerOpen)
        val chicken = AnimalCatalog.getAnimalById("chicken")!!
        vm.enterPlacementMode(PlacementSelection.AddAnimal(chicken))
        assertFalse(vm.uiState.value.isAnimalPickerOpen)

        // Open animal picker and buy all when all pens can be filled -> closes picker
        vm.openAnimalPicker()
        vm.assignAllAnimals(chicken)
        assertEquals(0, vm.getEmptyAnimalPensCount())
        assertFalse(vm.uiState.value.isAnimalPickerOpen)

        // Partial crop affordance: 1500 - 1 Silo (400) - 21 Crop Plots (1050) = 50 coins left.
        // Planting Wheat (5 coins each) fills 10 of 21 plots and leaves 11 empty -> picker stays open.
        val vmPartialCrops = GameViewModel(autoLoad = false, startLoop = false)
        vmPartialCrops.enterPlacementMode(PlacementSelection.Build(BuildingType.SILO))
        vmPartialCrops.onTileClick(vmPartialCrops.uiState.value.farmGrid.getTile(0, 0)!!)
        vmPartialCrops.enterPlacementMode(PlacementSelection.Build(BuildingType.CROP_PLOT))
        var placedPlots = 0
        for (r in 0 until 5) {
            for (c in 0 until 5) {
                if ((r == 0 && c == 0) || placedPlots >= 21) continue
                vmPartialCrops.onTileClick(vmPartialCrops.uiState.value.farmGrid.getTile(r, c)!!)
                placedPlots++
            }
        }
        assertEquals(50L, vmPartialCrops.uiState.value.player.coins)
        assertEquals(21, vmPartialCrops.getEmptyCropPlotsCount())

        vmPartialCrops.openPlantPicker()
        vmPartialCrops.plantAllCrops(wheat)
        assertEquals(11, vmPartialCrops.getEmptyCropPlotsCount())
        assertTrue(vmPartialCrops.uiState.value.isPlantPickerOpen)

        // Partial animal affordance: 1500 - 2 Silos (800) - 4 Animal Pens (600) = 100 coins left.
        // Buying Chickens (75 coins each) fills 1 of 4 pens and leaves 3 empty -> picker stays open.
        val vmPartialAnimals = GameViewModel(autoLoad = false, startLoop = false)
        vmPartialAnimals.enterPlacementMode(PlacementSelection.Build(BuildingType.SILO))
        vmPartialAnimals.onTileClick(vmPartialAnimals.uiState.value.farmGrid.getTile(0, 0)!!)
        vmPartialAnimals.onTileClick(vmPartialAnimals.uiState.value.farmGrid.getTile(0, 1)!!)
        vmPartialAnimals.enterPlacementMode(PlacementSelection.Build(BuildingType.ANIMAL_PEN))
        for (c in 0 until 4) {
            vmPartialAnimals.onTileClick(vmPartialAnimals.uiState.value.farmGrid.getTile(1, c)!!)
        }
        assertEquals(100L, vmPartialAnimals.uiState.value.player.coins)
        assertEquals(4, vmPartialAnimals.getEmptyAnimalPensCount())

        vmPartialAnimals.openAnimalPicker()
        vmPartialAnimals.assignAllAnimals(chicken)
        assertEquals(3, vmPartialAnimals.getEmptyAnimalPensCount())
        assertTrue(vmPartialAnimals.uiState.value.isAnimalPickerOpen)
    }

    @Test
    fun testDailyQuestsGenerationRolloverProgressClaimAndPersistence() {
        val player = Player(coins = 1500, level = 0, tier = 0)
        val day1Board = DailyQuestGenerator.generateForDay("2026-11-28", player)
        assertEquals("2026-11-28", day1Board.dateKey)
        assertEquals(3, day1Board.quests.size)
        assertEquals(3, day1Board.quests.map { it.type }.toSet().size)
        for (quest in day1Board.quests) {
            assertTrue(quest.rewardCoins > 0L)
            if (quest.type == DailyQuestType.HARVEST_SPECIFIC_CROP) {
                val crop = CropCatalog.getCropById(quest.targetItemId!!)!!
                assertTrue(player.level >= crop.unlockLevel, "Daily quest crop must be unlocked")
            }
        }

        // Test day rollover + deterministic quest progress, claiming, and double-claim prevention
        var fakeDate = "2026-11-28"
        val vm = GameViewModel(autoLoad = false, startLoop = false, dateProvider = { fakeDate })
        assertEquals("2026-11-28", vm.uiState.value.dailyQuestBoard.dateKey)
        assertEquals(3, vm.uiState.value.dailyQuestBoard.quests.size)

        // Advance day and verify automatic rollover to 3 fresh quests
        fakeDate = "2026-11-29"
        vm.refreshDailyQuestsIfNeeded(saveOnRefresh = false)
        assertEquals("2026-11-29", vm.uiState.value.dailyQuestBoard.dateKey)
        assertEquals(3, vm.uiState.value.dailyQuestBoard.quests.size)

        // Inject known quests via backup import to verify plant, harvest, sell tracking & claiming
        val knownBoard = DailyQuestBoard(
            dateKey = "2026-11-29",
            quests = listOf(
                DailyQuest(
                    id = "q_plant",
                    type = DailyQuestType.PLANT_CROPS,
                    title = "Plant 2 crops",
                    icon = "🌱",
                    targetCount = 2,
                    rewardCoins = 250L
                ),
                DailyQuest(
                    id = "q_harvest",
                    type = DailyQuestType.HARVEST_SPECIFIC_CROP,
                    title = "Harvest 1 Wheat",
                    icon = "🌾",
                    targetItemId = "wheat",
                    targetCount = 1,
                    rewardCoins = 180L
                ),
                DailyQuest(
                    id = "q_sell",
                    type = DailyQuestType.SELL_ITEMS,
                    title = "Sell 1 items from Silo",
                    icon = "🧺",
                    targetCount = 1,
                    rewardCoins = 200L
                )
            )
        )
        val wheat = CropCatalog.getCropById("wheat")!!
        val seededGrid = FarmGridConfig.createBlankFarm()
            .updateTile(0, 0) { it.copy(structure = TileStructure.SiloBuilding(level = 1)) }
            .updateTile(0, 1) { it.copy(structure = TileStructure.CropPlot()) }
            .updateTile(0, 2) { it.copy(structure = TileStructure.CropPlot()) }
            .updateTile(1, 0) { it.copy(structure = TileStructure.CropPlot(crop = wheat, growthProgressSec = wheat.growthTimeSeconds.toFloat())) }
        val seededState = GameState(
            player = Player(coins = 500, level = 0, tier = 0),
            farmGrid = seededGrid,
            silo = Silo(maxCapacity = 50),
            dailyQuestBoard = knownBoard
        )
        val payload = LocalSaveBackupManager.exportBackupPayload(seededState)
        assertTrue(payload.contains("DAILY_QUEST_DATE:2026-11-29"))
        assertTrue(payload.contains("DAILY_QUESTS:"))

        vm.importFarmBackupFromPayload(payload)
        assertEquals(3, vm.uiState.value.dailyQuestBoard.quests.size)
        assertEquals("2026-11-29", vm.uiState.value.dailyQuestBoard.dateKey)

        // 1. Plant 2 wheat -> completes q_plant
        vm.plantAllCrops(wheat)
        val afterPlant = vm.uiState.value.dailyQuestBoard.quests.first { it.id == "q_plant" }
        assertEquals(2, afterPlant.currentProgress)
        assertTrue(afterPlant.canClaim)

        // 2. Harvest ready wheat -> completes q_harvest
        vm.harvestAllReady()
        val afterHarvest = vm.uiState.value.dailyQuestBoard.quests.first { it.id == "q_harvest" }
        assertEquals(1, afterHarvest.currentProgress)
        assertTrue(afterHarvest.canClaim)

        // 3. Sell wheat from silo -> completes q_sell
        vm.sellAllSilo()
        val afterSell = vm.uiState.value.dailyQuestBoard.quests.first { it.id == "q_sell" }
        assertEquals(1, afterSell.currentProgress)
        assertTrue(afterSell.canClaim)
        assertEquals(3, vm.uiState.value.dailyQuestBoard.unclaimedCompletedCount)

        // Claim individual quest and ensure double-claim does nothing
        val coinsBeforeClaim = vm.uiState.value.player.coins
        vm.claimDailyQuest("q_plant")
        assertEquals(coinsBeforeClaim + 250L, vm.uiState.value.player.coins)
        vm.claimDailyQuest("q_plant")
        assertEquals(coinsBeforeClaim + 250L, vm.uiState.value.player.coins)

        // Claim remaining quests with Claim All
        vm.claimAllCompletedDailyQuests()
        assertEquals(coinsBeforeClaim + 250L + 180L + 200L, vm.uiState.value.player.coins)
        assertTrue(vm.uiState.value.dailyQuestBoard.allClaimed)
        assertEquals(0, vm.uiState.value.dailyQuestBoard.unclaimedCompletedCount)

        // Verify claimed quest state round-trips through backup serialization
        val roundTripped = LocalSaveBackupManager.importSaveFromPayload(
            LocalSaveBackupManager.exportBackupPayload(vm.uiState.value)
        ).getOrThrow()
        assertTrue(roundTripped.dailyQuestBoard.allClaimed)
    }

    @Test
    fun testSprinklerAffectedAreaAndClickToggle() {
        val grid = FarmGridConfig.createBlankFarm()
            .updateTile(2, 2) { it.copy(structure = TileStructure.Sprinkler(range = 1)) }
            .updateTile(0, 0) { it.copy(structure = TileStructure.Sprinkler(range = 1)) }

        // Center sprinkler covers full 3x3 = 9 tiles
        val centerTile = grid.getTile(2, 2)!!
        val centerArea = FarmGridConfig.getSprinklerAffectedCoordinates(grid, centerTile)
        assertEquals(9, centerArea.size)
        assertTrue(centerArea.contains(1 to 1))
        assertTrue(centerArea.contains(3 to 3))
        assertFalse(centerArea.contains(0 to 0))

        // Corner sprinkler clamps to 2x2 = 4 in-bounds tiles
        val cornerTile = grid.getTile(0, 0)!!
        val cornerArea = FarmGridConfig.getSprinklerAffectedCoordinates(grid, cornerTile)
        assertEquals(setOf(0 to 0, 1 to 0, 0 to 1, 1 to 1), cornerArea)

        // Clicking a sprinkler selects it; clicking the same sprinkler again clears selection
        val vm = GameViewModel(autoLoad = false, startLoop = false)
        vm.enterPlacementMode(PlacementSelection.Build(BuildingType.SPRINKLER))
        vm.onTileClick(vm.uiState.value.farmGrid.getTile(2, 2)!!)
        vm.cancelPlacementMode()

        val placedSprinkler = vm.uiState.value.farmGrid.getTile(2, 2)!!
        // Clear selection first, then click sprinkler to toggle on, then click again to toggle off
        vm.clearSelectedTile()
        assertNull(vm.uiState.value.selectedTile)

        vm.onTileClick(placedSprinkler)
        assertEquals(2 to 2, vm.uiState.value.selectedTile?.let { it.x to it.y })

        vm.onTileClick(placedSprinkler)
        assertNull(vm.uiState.value.selectedTile)
    }
}
