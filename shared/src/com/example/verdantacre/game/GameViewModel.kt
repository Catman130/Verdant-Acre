package com.example.verdantacre.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.verdantacre.model.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class BuildingType(val displayName: String, val cost: Long, val icon: String, val description: String) {
    CROP_PLOT("Crop Plot", 50, "🌱", "A 5x5 plot to plant and harvest crops"),
    ANIMAL_PEN("Animal Pen", 150, "🛖", "Houses animals to produce animal goods"),
    SPRINKLER("Sprinkler", 300, "🚰", "Waters crops in 3x3 tiles, doubling growth rate"),
    SILO("Silo Upgrade", 400, "🌾", "Increases Silo storage capacity by +50"),
    FARM_EXPANSION("Expand 5x5 Grid", 500, "🚜", "Unlocks a new 5x5 farm square plot")
}

data class GameState(
    val player: Player = Player(coins = 500, xp = 0, level = 0),
    val farmSquares: List<FarmSquare> = listOf(FarmGridConfig.createDefaultSquare(SquareDirection.CENTER)),
    val season: Season = Season.SPRING,
    val seasonTimerSeconds: Int = SeasonConfig.SEASON_DURATION_SECONDS,
    val seasonalBonusCrops: Set<String> = SeasonConfig.rollSeasonalBonusCrops(CropCatalog.ALL_CROPS),
    val silo: Silo = Silo(),
    val selectedTile: FarmTile? = null,
    val isPlantPickerOpen: Boolean = false,
    val isBuildMenuOpen: Boolean = false,
    val isSiloDialogOpen: Boolean = false,
    val isPrestigeDialogOpen: Boolean = false,
    val offlineWelcomeResult: OfflineSimulationResult? = null,
    val toastMessage: String? = null,
    val lastSavedTimestampMillis: Long = 0L
)

class GameViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(GameState())
    val uiState: StateFlow<GameState> = _uiState.asStateFlow()

    private var gameLoopJob: Job? = null

    init {
        startRealTimeLoop()
    }

    private fun startRealTimeLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                tickSecond()
            }
        }
    }

    private fun tickSecond() {
        _uiState.update { currentState ->
            var newSeasonTimer = currentState.seasonTimerSeconds - 1
            var newSeason = currentState.season
            var newBonusCrops = currentState.seasonalBonusCrops

            if (newSeasonTimer <= 0) {
                newSeasonTimer = SeasonConfig.SEASON_DURATION_SECONDS
                newSeason = currentState.season.next()
                newBonusCrops = SeasonConfig.rollSeasonalBonusCrops(CropCatalog.ALL_CROPS)
            }

            // Calculate sprinkler coverage
            val wateredTiles = getWateredTiles(currentState.farmSquares)
            val speedMultiplier = currentState.player.speedBonusMultiplier

            // Update tiles growth and produce
            val updatedSquares = currentState.farmSquares.map { square ->
                val updatedTiles = square.tiles.map { row ->
                    row.map { tile ->
                        val newStructure = when (val struct = tile.structure) {
                            is TileStructure.CropPlot -> {
                                if (struct.crop != null && struct.growthProgressSec < struct.crop.growthTimeSeconds) {
                                    val isWatered = wateredTiles.contains(tile.squareIndex to (tile.x to tile.y))
                                    val baseSpeed = if (isWatered) 2.0f else 1.0f
                                    val growthSpeed = baseSpeed * speedMultiplier
                                    val newProgress = (struct.growthProgressSec + growthSpeed).coerceAtMost(struct.crop.growthTimeSeconds.toFloat())
                                    struct.copy(growthProgressSec = newProgress, isWatered = isWatered)
                                } else struct
                            }
                            is TileStructure.AnimalPen -> {
                                if (struct.animal != null && struct.produceProgressSec < struct.animal.produceTimeSeconds) {
                                    val produceSpeed = 1.0f * speedMultiplier
                                    val newProgress = (struct.produceProgressSec + produceSpeed).coerceAtMost(struct.animal.produceTimeSeconds.toFloat())
                                    struct.copy(produceProgressSec = newProgress)
                                } else struct
                            }
                            else -> struct
                        }
                        tile.copy(structure = newStructure)
                    }
                }
                square.copy(tiles = updatedTiles)
            }

            // Keep selectedTile sync
            val updatedSelected = currentState.selectedTile?.let { sel ->
                updatedSquares.firstOrNull { it.direction.index == sel.squareIndex }
                    ?.tiles?.getOrNull(sel.y)?.getOrNull(sel.x)
            }

            currentState.copy(
                seasonTimerSeconds = newSeasonTimer,
                season = newSeason,
                seasonalBonusCrops = newBonusCrops,
                farmSquares = updatedSquares,
                selectedTile = updatedSelected
            )
        }
    }

    private fun getWateredTiles(squares: List<FarmSquare>): Set<Pair<Int, Pair<Int, Int>>> {
        val set = mutableSetOf<Pair<Int, Pair<Int, Int>>>()
        for (square in squares) {
            for (row in square.tiles) {
                for (tile in row) {
                    if (tile.structure is TileStructure.Sprinkler) {
                        val range = tile.structure.range
                        for (dy in -range..range) {
                            for (dx in -range..range) {
                                val nx = tile.x + dx
                                val ny = tile.y + dy
                                if (nx in 0 until FarmGridConfig.SQUARE_SIZE && ny in 0 until FarmGridConfig.SQUARE_SIZE) {
                                    set.add(tile.squareIndex to (nx to ny))
                                }
                            }
                        }
                    }
                }
            }
        }
        return set
    }

    fun selectTile(tile: FarmTile) {
        _uiState.update { it.copy(selectedTile = tile) }
    }

    fun openPlantPicker() {
        _uiState.update { it.copy(isPlantPickerOpen = true) }
    }

    fun closePlantPicker() {
        _uiState.update { it.copy(isPlantPickerOpen = false) }
    }

    fun openBuildMenu() {
        _uiState.update { it.copy(isBuildMenuOpen = true) }
    }

    fun closeBuildMenu() {
        _uiState.update { it.copy(isBuildMenuOpen = false) }
    }

    fun openSiloDialog() {
        _uiState.update { it.copy(isSiloDialogOpen = true) }
    }

    fun closeSiloDialog() {
        _uiState.update { it.copy(isSiloDialogOpen = false) }
    }

    fun openPrestigeDialog() {
        _uiState.update { it.copy(isPrestigeDialogOpen = true) }
    }

    fun closePrestigeDialog() {
        _uiState.update { it.copy(isPrestigeDialogOpen = false) }
    }

    fun plantCrop(crop: Crop) {
        val selected = _uiState.value.selectedTile ?: return
        val currentPlot = selected.structure as? TileStructure.CropPlot ?: return

        if (currentPlot.crop != null) {
            showToast("Tile already has a crop!")
            return
        }

        if (_uiState.value.player.level < crop.unlockLevel) {
            showToast("Requires Level ${crop.unlockLevel}!")
            return
        }

        val updatedSquares = _uiState.value.farmSquares.map { square ->
            if (square.direction.index == selected.squareIndex) {
                val updatedTiles = square.tiles.map { row ->
                    row.map { tile ->
                        if (tile.x == selected.x && tile.y == selected.y) {
                            tile.copy(structure = TileStructure.CropPlot(crop = crop, growthProgressSec = 0f))
                        } else tile
                    }
                }
                square.copy(tiles = updatedTiles)
            } else square
        }

        _uiState.update { state ->
            val updatedSelected = updatedSquares.firstOrNull { it.direction.index == selected.squareIndex }
                ?.tiles?.getOrNull(selected.y)?.getOrNull(selected.x)
            state.copy(
                farmSquares = updatedSquares,
                selectedTile = updatedSelected,
                isPlantPickerOpen = false,
                toastMessage = "Planted ${crop.name}!"
            )
        }
    }

    fun assignAnimal(animal: Animal) {
        val selected = _uiState.value.selectedTile ?: return
        val currentPen = selected.structure as? TileStructure.AnimalPen ?: return

        if (currentPen.animal != null) {
            showToast("Pen already has an animal!")
            return
        }

        if (_uiState.value.player.level < animal.unlockLevel) {
            showToast("Requires Level ${animal.unlockLevel}!")
            return
        }

        val updatedSquares = _uiState.value.farmSquares.map { square ->
            if (square.direction.index == selected.squareIndex) {
                val updatedTiles = square.tiles.map { row ->
                    row.map { tile ->
                        if (tile.x == selected.x && tile.y == selected.y) {
                            tile.copy(structure = TileStructure.AnimalPen(animal = animal, produceProgressSec = 0f))
                        } else tile
                    }
                }
                square.copy(tiles = updatedTiles)
            } else square
        }

        _uiState.update { state ->
            val updatedSelected = updatedSquares.firstOrNull { it.direction.index == selected.squareIndex }
                ?.tiles?.getOrNull(selected.y)?.getOrNull(selected.x)
            state.copy(
                farmSquares = updatedSquares,
                selectedTile = updatedSelected,
                toastMessage = "Added ${animal.name} to pen!"
            )
        }
    }

    fun harvestTile(tile: FarmTile) {
        val state = _uiState.value
        when (val struct = tile.structure) {
            is TileStructure.CropPlot -> {
                val crop = struct.crop ?: return
                if (struct.growthProgressSec < crop.growthTimeSeconds) {
                    showToast("${crop.name} is still growing!")
                    return
                }

                if (!state.silo.canStore(1)) {
                    showToast("Silo is full! Upgrade Silo or sell items first.")
                    return
                }

                val newSilo = state.silo.addItem(crop.id, 1)
                val newPlayer = state.player.addXp(crop.xpReward)

                val updatedSquares = state.farmSquares.map { square ->
                    if (square.direction.index == tile.squareIndex) {
                        val newTiles = square.tiles.map { row ->
                            row.map { t ->
                                if (t.x == tile.x && t.y == tile.y) {
                                    t.copy(structure = TileStructure.CropPlot(crop = null, growthProgressSec = 0f))
                                } else t
                            }
                        }
                        square.copy(tiles = newTiles)
                    } else square
                }

                val updatedSelected = updatedSquares.firstOrNull { it.direction.index == tile.squareIndex }
                    ?.tiles?.getOrNull(tile.y)?.getOrNull(tile.x)

                _uiState.update {
                    it.copy(
                        farmSquares = updatedSquares,
                        silo = newSilo,
                        player = newPlayer,
                        selectedTile = updatedSelected,
                        toastMessage = "Harvested ${crop.name}! Stored in Silo."
                    )
                }
            }
            is TileStructure.AnimalPen -> {
                val animal = struct.animal ?: return
                if (struct.produceProgressSec < animal.produceTimeSeconds) {
                    showToast("${animal.name} hasn't produced yet!")
                    return
                }

                if (!state.silo.canStore(1)) {
                    showToast("Silo is full! Upgrade Silo or sell items first.")
                    return
                }

                val newSilo = state.silo.addItem(animal.id, 1)
                val newPlayer = state.player.addXp(animal.xpReward)

                val updatedSquares = state.farmSquares.map { square ->
                    if (square.direction.index == tile.squareIndex) {
                        val newTiles = square.tiles.map { row ->
                            row.map { t ->
                                if (t.x == tile.x && t.y == tile.y) {
                                    t.copy(structure = struct.copy(produceProgressSec = 0f))
                                } else t
                            }
                        }
                        square.copy(tiles = newTiles)
                    } else square
                }

                val updatedSelected = updatedSquares.firstOrNull { it.direction.index == tile.squareIndex }
                    ?.tiles?.getOrNull(tile.y)?.getOrNull(tile.x)

                _uiState.update {
                    it.copy(
                        farmSquares = updatedSquares,
                        silo = newSilo,
                        player = newPlayer,
                        selectedTile = updatedSelected,
                        toastMessage = "Harvested ${animal.productName}! Stored in Silo."
                    )
                }
            }
            else -> {}
        }
    }

    fun buildStructure(buildingType: BuildingType) {
        val state = _uiState.value
        val selected = state.selectedTile

        if (buildingType == BuildingType.FARM_EXPANSION) {
            expandFarmSquare()
            return
        }

        if (buildingType == BuildingType.SILO) {
            upgradeSilo()
            return
        }

        if (selected == null) {
            showToast("Select an empty tile to build on!")
            return
        }

        if (selected.structure !is TileStructure.Empty) {
            showToast("Tile already has a building!")
            return
        }

        if (!state.player.canAfford(buildingType.cost)) {
            showToast("Not enough coins! Cost: ${buildingType.cost}")
            return
        }

        val newStructure: TileStructure = when (buildingType) {
            BuildingType.CROP_PLOT -> TileStructure.CropPlot()
            BuildingType.ANIMAL_PEN -> TileStructure.AnimalPen()
            BuildingType.SPRINKLER -> TileStructure.Sprinkler()
            BuildingType.SILO -> TileStructure.SiloBuilding
            BuildingType.FARM_EXPANSION -> TileStructure.Empty
        }

        val newPlayer = state.player.spendCoins(buildingType.cost)
        val updatedSquares = state.farmSquares.map { square ->
            if (square.direction.index == selected.squareIndex) {
                val newTiles = square.tiles.map { row ->
                    row.map { t ->
                        if (t.x == selected.x && t.y == selected.y) {
                            t.copy(structure = newStructure)
                        } else t
                    }
                }
                square.copy(tiles = newTiles)
            } else square
        }

        val updatedSelected = updatedSquares.firstOrNull { it.direction.index == selected.squareIndex }
            ?.tiles?.getOrNull(selected.y)?.getOrNull(selected.x)

        _uiState.update {
            it.copy(
                player = newPlayer,
                farmSquares = updatedSquares,
                selectedTile = updatedSelected,
                isBuildMenuOpen = false,
                toastMessage = "Built ${buildingType.displayName}!"
            )
        }
    }

    fun upgradeSilo() {
        val state = _uiState.value
        val cost = state.silo.upgradeCost

        if (!state.player.canAfford(cost)) {
            showToast("Need $cost coins for Silo Upgrade!")
            return
        }

        val newPlayer = state.player.spendCoins(cost)
        val newSilo = state.silo.upgrade()

        _uiState.update {
            it.copy(
                player = newPlayer,
                silo = newSilo,
                isBuildMenuOpen = false,
                toastMessage = "Silo upgraded to Level ${newSilo.level} (Capacity: ${newSilo.maxCapacity})!"
            )
        }
    }

    fun expandFarmSquare() {
        val state = _uiState.value
        val currentSquares = state.farmSquares
        val unlockedIndices = currentSquares.map { it.direction.index }.toSet()

        val nextDirection = SquareDirection.entries.firstOrNull { it.index !in unlockedIndices }
        if (nextDirection == null) {
            showToast("All farm squares are already unlocked!")
            return
        }

        val cost = FarmGridConfig.getExpansionCost(currentSquares.size)
        if (!state.player.canAfford(cost)) {
            showToast("Need $cost coins to unlock ${nextDirection.label}!")
            return
        }

        val newSquare = FarmGridConfig.createDefaultSquare(nextDirection)
        val newPlayer = state.player.spendCoins(cost)

        _uiState.update {
            it.copy(
                player = newPlayer,
                farmSquares = currentSquares + newSquare,
                isBuildMenuOpen = false,
                toastMessage = "Unlocked ${nextDirection.label} (5x5 grid)!"
            )
        }
    }

    fun sellSiloItem(itemId: String, quantityToSell: Int = 1) {
        val state = _uiState.value
        val availableQuantity = state.silo.storage[itemId] ?: return
        if (availableQuantity <= 0 || quantityToSell <= 0) return

        val actualQuantity = quantityToSell.coerceAtMost(availableQuantity)

        val crop = CropCatalog.getCropById(itemId)
        val animal = AnimalCatalog.getAnimalById(itemId)

        val basePrice = crop?.baseSellPrice ?: animal?.baseSellPrice ?: 10
        val isSeasonalBonus = crop != null && state.seasonalBonusCrops.contains(crop.id)
        val seasonalMultiplier = if (isSeasonalBonus) 2f else 1f
        val sellMultiplier = if (crop != null) state.player.cropSellBonusMultiplier else 1.0f
        val unitPrice = (basePrice * seasonalMultiplier * sellMultiplier).toLong().coerceAtLeast(1L)
        val totalEarned = unitPrice * actualQuantity

        val newSilo = state.silo.removeItem(itemId, actualQuantity)
        var newPlayer = state.player.addCoins(totalEarned)
        if (crop != null) {
            newPlayer = newPlayer.incrementCropsSold(actualQuantity)
        }

        val itemName = crop?.name ?: animal?.productName ?: "Item"
        val bonusText = if (isSeasonalBonus) " (2x Seasonal Bonus!)" else ""

        _uiState.update {
            it.copy(
                silo = newSilo,
                player = newPlayer,
                toastMessage = "Sold $actualQuantity x $itemName for $totalEarned coins$bonusText"
            )
        }
    }

    fun sellAllSilo() {
        val state = _uiState.value
        if (state.silo.storage.isEmpty()) {
            showToast("Silo is empty!")
            return
        }

        var totalCoins = 0L
        var totalCropsSoldInTx = 0
        for ((itemId, qty) in state.silo.storage) {
            val crop = CropCatalog.getCropById(itemId)
            val animal = AnimalCatalog.getAnimalById(itemId)
            val basePrice = crop?.baseSellPrice ?: animal?.baseSellPrice ?: 10
            val isSeasonal = crop != null && state.seasonalBonusCrops.contains(crop.id)
            val seasonalMultiplier = if (isSeasonal) 2f else 1f
            val sellMultiplier = if (crop != null) state.player.cropSellBonusMultiplier else 1.0f
            val unitPrice = (basePrice * seasonalMultiplier * sellMultiplier).toLong().coerceAtLeast(1L)
            totalCoins += unitPrice * qty
            if (crop != null) {
                totalCropsSoldInTx += qty
            }
        }

        val newSilo = state.silo.clearAll()
        var newPlayer = state.player.addCoins(totalCoins)
        if (totalCropsSoldInTx > 0) {
            newPlayer = newPlayer.incrementCropsSold(totalCropsSoldInTx)
        }

        _uiState.update {
            it.copy(
                silo = newSilo,
                player = newPlayer,
                toastMessage = "Sold all Silo inventory for $totalCoins coins!"
            )
        }
    }

    fun performTierLevelUp() {
        val state = _uiState.value
        val player = state.player
        val reqs = PrestigeRequirements.forTier(player.tier)

        if (!reqs.isMet(player, state.farmSquares.size)) {
            showToast("Requirements not met for Tier ${player.tier + 1}!")
            return
        }

        val newPlayer = player.levelUpTier(reqs.requiredGold)

        _uiState.update {
            it.copy(
                player = newPlayer,
                isPrestigeDialogOpen = false,
                toastMessage = "🎉 Level Up! Reached Tier ${newPlayer.tier}! Max player level is now ${newPlayer.maxLevelForTier}!"
            )
        }
    }

    fun processOfflineTime(lastTimestampMillis: Long, currentTimestampMillis: Long) {
        if (lastTimestampMillis <= 0L) return
        val elapsedSec = ((currentTimestampMillis - lastTimestampMillis) / 1000L).toInt()
        if (elapsedSec < 5) return // Ignore trivial deltas

        val state = _uiState.value
        val result = OfflineProgressManager.processOfflineTime(
            initialSquares = state.farmSquares,
            initialSeason = state.season,
            initialSeasonTimerSec = state.seasonTimerSeconds,
            initialBonusCrops = state.seasonalBonusCrops,
            initialSilo = state.silo,
            elapsedSeconds = elapsedSec,
            speedBonusMultiplier = state.player.speedBonusMultiplier
        )

        _uiState.update {
            it.copy(
                farmSquares = result.finalSquares,
                season = result.finalSeason,
                seasonTimerSeconds = result.finalSeasonTimerSec,
                seasonalBonusCrops = result.finalBonusCrops,
                silo = result.finalSilo,
                offlineWelcomeResult = result
            )
        }
    }

    fun dismissOfflineWelcome() {
        _uiState.update { it.copy(offlineWelcomeResult = null) }
    }

    fun showToast(msg: String) {
        _uiState.update { it.copy(toastMessage = msg) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }
}
