package com.example.verdantacre.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.verdantacre.getCurrentLocalDateKey
import com.example.verdantacre.getCurrentTimeMillis
import com.example.verdantacre.model.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

enum class BuildingType(val displayName: String, val cost: Long, val icon: String, val description: String) {
    CROP_PLOT("Crop Plot", 50, "🌱", "A plot to plant and harvest crops"),
    ANIMAL_PEN("Animal Pen", 150, "🛖", "Houses animals to produce animal goods"),
    SPRINKLER("Sprinkler", 300, "🚰", "Waters crops in 3x3 tiles, doubling growth rate"),
    SILO("Silo", SiloConfig.BASE_BUILD_COST, "🏗️", "Placeable storage (+50 cap, upgradeable up to Lv 3)"),
    FARM_EXPANSION("Expand Farm", 500, "🚜", "Expands your farm +1 tile in all directions"),
    DEMOLISH("Demolish Structure", 0, "🧹", "Remove building or plot for a 50% coin refund")
}

data class GameState(
    val player: Player = Player(coins = FarmGridConfig.STARTING_COINS, xp = 0, level = 0),
    val farmGrid: FarmGrid = FarmGridConfig.createBlankFarm(),
    val season: Season = Season.SPRING,
    val seasonTimerSeconds: Int = SeasonConfig.SEASON_DURATION_SECONDS,
    val seasonalBonusCrops: Set<String> = SeasonConfig.rollSeasonalBonusCrops(CropCatalog.ALL_CROPS),
    val silo: Silo = Silo(maxCapacity = 0),
    val dailyQuestBoard: DailyQuestBoard = DailyQuestGenerator.generateForDay(
        dateKey = getCurrentLocalDateKey(),
        player = Player(coins = FarmGridConfig.STARTING_COINS, xp = 0, level = 0)
    ),
    val selectedTile: FarmTile? = null,
    val isPlantPickerOpen: Boolean = false,
    val isAnimalPickerOpen: Boolean = false,
    val isBuildMenuOpen: Boolean = false,
    val isSiloDialogOpen: Boolean = false,
    val isPrestigeDialogOpen: Boolean = false,
    val isBackupDialogOpen: Boolean = false,
    val isDailyQuestsDialogOpen: Boolean = false,
    val isLocalResetConfirmOpen: Boolean = false,
    val isExpandConfirmOpen: Boolean = false,
    val backupPayloadCode: String = "",
    val activePlacement: PlacementSelection? = null,
    val demolishTargetTile: FarmTile? = null,
    val offlineWelcomeResult: OfflineSimulationResult? = null,
    val toastMessage: String? = null,
    val lastSavedTimestampMillis: Long = 0L
)

class GameViewModel(
    autoLoad: Boolean = true,
    startLoop: Boolean = true,
    private val dateProvider: () -> String = { getCurrentLocalDateKey() }
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        GameState(
            dailyQuestBoard = DailyQuestGenerator.generateForDay(
                dateKey = dateProvider(),
                player = Player(coins = FarmGridConfig.STARTING_COINS, xp = 0, level = 0)
            )
        )
    )
    val uiState: StateFlow<GameState> = _uiState.asStateFlow()

    private var gameLoopJob: Job? = null
    private var secondsSinceLastAutoSave = 0
    private var wasBackgrounded = false

    init {
        if (autoLoad) {
            loadAutoSaveIfPresent()
        }
        refreshDailyQuestsIfNeeded(saveOnRefresh = false)
        if (startLoop) {
            startRealTimeLoop()
        }
    }

    private fun loadAutoSaveIfPresent() {
        val result = LocalSaveBackupManager.loadAutoSave()
        if (result.isSuccess) {
            val restoredState = result.getOrThrow()
            _uiState.value = restoredState
            if (restoredState.lastSavedTimestampMillis > 0L) {
                processOfflineTime(restoredState.lastSavedTimestampMillis, getCurrentTimeMillis())
            }
            refreshDailyQuestsIfNeeded(saveOnRefresh = true)
        }
    }

    fun refreshDailyQuestsIfNeeded(saveOnRefresh: Boolean = true) {
        val today = dateProvider()
        val current = _uiState.value
        if (current.dailyQuestBoard.dateKey != today || current.dailyQuestBoard.quests.size != DailyQuestGenerator.DAILY_QUEST_COUNT) {
            val freshBoard = DailyQuestGenerator.generateForDay(today, current.player)
            _uiState.update { it.copy(dailyQuestBoard = freshBoard) }
            if (saveOnRefresh) {
                saveNow()
            }
        }
    }

    fun saveNow() {
        val now = getCurrentTimeMillis()
        _uiState.update { it.copy(lastSavedTimestampMillis = now) }
        LocalSaveBackupManager.saveAutoSave(_uiState.value, timestampMillis = now)
        secondsSinceLastAutoSave = 0
    }

    fun onAppBackgrounded() {
        wasBackgrounded = true
        saveNow()
    }

    fun onAppResumed() {
        if (!wasBackgrounded) return
        wasBackgrounded = false
        val lastSaved = _uiState.value.lastSavedTimestampMillis
        if (lastSaved > 0L) {
            processOfflineTime(lastSaved, getCurrentTimeMillis())
        }
        refreshDailyQuestsIfNeeded(saveOnRefresh = true)
    }

    override fun onCleared() {
        saveNow()
        super.onCleared()
    }

    private fun startRealTimeLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = viewModelScope.launch {
            while (true) {
                delay(1.seconds)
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

            val wateredCoords = FarmGridConfig.getWateredCoordinates(currentState.farmGrid)
            val speedMultiplier = currentState.player.speedBonusMultiplier

            val updatedTiles = currentState.farmGrid.tiles.map { row ->
                row.map { tile ->
                    val newStructure = when (val struct = tile.structure) {
                        is TileStructure.CropPlot -> {
                            val isWatered = wateredCoords.contains(tile.x to tile.y)
                            if (struct.crop != null && struct.growthProgressSec < struct.crop.growthTimeSeconds) {
                                val baseSpeed = if (isWatered) 2.0f else 1.0f
                                val growthSpeed = baseSpeed * speedMultiplier
                                val newProgress = (struct.growthProgressSec + growthSpeed)
                                    .coerceAtMost(struct.crop.growthTimeSeconds.toFloat())
                                struct.copy(growthProgressSec = newProgress, isWatered = isWatered)
                            } else if (struct.isWatered != isWatered) {
                                struct.copy(isWatered = isWatered)
                            } else struct
                        }
                        is TileStructure.AnimalPen -> {
                            if (struct.animal != null && struct.produceProgressSec < struct.animal.produceTimeSeconds) {
                                val produceSpeed = 1.0f * speedMultiplier
                                val newProgress = (struct.produceProgressSec + produceSpeed)
                                    .coerceAtMost(struct.animal.produceTimeSeconds.toFloat())
                                struct.copy(produceProgressSec = newProgress)
                            } else struct
                        }
                        else -> struct
                    }
                    tile.copy(structure = newStructure)
                }
            }

            val updatedGrid = currentState.farmGrid.copy(tiles = updatedTiles)
            val updatedSelected = currentState.selectedTile?.let { sel ->
                updatedGrid.getTile(sel.x, sel.y)
            }
            val updatedPlacement = when (val placement = currentState.activePlacement) {
                is PlacementSelection.Move -> placement.copy(
                    sourceTile = placement.sourceTile?.let { src -> updatedGrid.getTile(src.x, src.y) }
                )
                else -> placement
            }

            val today = dateProvider()
            val refreshedQuests = if (currentState.dailyQuestBoard.dateKey != today) {
                DailyQuestGenerator.generateForDay(today, currentState.player)
            } else {
                currentState.dailyQuestBoard
            }

            currentState.copy(
                seasonTimerSeconds = newSeasonTimer,
                season = newSeason,
                seasonalBonusCrops = newBonusCrops,
                farmGrid = updatedGrid,
                dailyQuestBoard = refreshedQuests,
                selectedTile = updatedSelected,
                activePlacement = updatedPlacement
            )
        }

        secondsSinceLastAutoSave++
        if (secondsSinceLastAutoSave >= 5) {
            saveNow()
        }
    }

    fun selectTile(tile: FarmTile) {
        _uiState.update { it.copy(selectedTile = tile) }
    }

    fun clearSelectedTile() {
        _uiState.update { it.copy(selectedTile = null) }
    }

    fun onTileClick(tile: FarmTile) {
        val state = _uiState.value
        if (state.activePlacement != null) {
            placeItemOnTile(tile)
            return
        }

        when (val struct = tile.structure) {
            is TileStructure.CropPlot -> {
                if (struct.isReadyForHarvest) {
                    harvestTile(tile)
                    return
                }
            }
            is TileStructure.AnimalPen -> {
                if (struct.isReadyForHarvest) {
                    harvestTile(tile)
                    return
                }
            }
            is TileStructure.SiloBuilding -> {
                selectTile(tile)
                openSiloDialog()
                return
            }
            is TileStructure.Sprinkler -> {
                val alreadySelected = state.selectedTile?.x == tile.x && state.selectedTile.y == tile.y
                if (alreadySelected) {
                    clearSelectedTile()
                } else {
                    selectTile(tile)
                }
                return
            }
            else -> {}
        }
        selectTile(tile)
    }

    fun enterPlacementMode(selection: PlacementSelection) {
        _uiState.update {
            it.copy(
                activePlacement = selection,
                isPlantPickerOpen = false,
                isAnimalPickerOpen = false,
                isBuildMenuOpen = false,
                toastMessage = when (selection) {
                    is PlacementSelection.PlantCrop -> "Targeting: Plant ${selection.crop.name} (${selection.crop.seedCost} 🪙). Tap an empty plot!"
                    is PlacementSelection.AddAnimal -> "Targeting: Add ${selection.animal.name} (${selection.animal.buyCost} 🪙). Tap an empty pen!"
                    is PlacementSelection.Build -> "Targeting: Build ${selection.buildingType.displayName} (${selection.buildingType.cost} 🪙). Tap an empty tile!"
                    is PlacementSelection.Move -> "Move Mode: Tap a tile with a building or plot to move it!"
                    is PlacementSelection.Demolish -> "Targeting: Demolish. Tap a tile for 50% refund!"
                }
            )
        }
    }

    fun cancelPlacementMode() {
        _uiState.update { it.copy(activePlacement = null) }
    }

    fun placeItemOnTile(target: FarmTile) {
        val state = _uiState.value
        val placement = state.activePlacement ?: return

        when (placement) {
            is PlacementSelection.PlantCrop -> {
                when (val struct = target.structure) {
                    is TileStructure.Empty -> {
                        showToast("Build a Crop Plot first from the Build Menu!")
                        return
                    }
                    is TileStructure.CropPlot -> {
                        if (struct.crop != null) {
                            showToast("Plot already has a crop!")
                            return
                        }
                    }
                    else -> {
                        showToast("Can only plant crops on an empty Crop Plot!")
                        return
                    }
                }
                plantCropOnSpecificTile(target, placement.crop)
            }
            is PlacementSelection.AddAnimal -> {
                when (val struct = target.structure) {
                    is TileStructure.Empty -> {
                        showToast("Build an Animal Pen first from the Build Menu!")
                        return
                    }
                    is TileStructure.AnimalPen -> {
                        if (struct.animal != null) {
                            showToast("Pen already has an animal!")
                            return
                        }
                    }
                    else -> {
                        showToast("Can only add animals to an empty Animal Pen!")
                        return
                    }
                }
                assignAnimalToSpecificTile(target, placement.animal)
            }
            is PlacementSelection.Build -> {
                when (placement.buildingType) {
                    BuildingType.DEMOLISH -> openDemolishConfirm(target)
                    BuildingType.FARM_EXPANSION -> openExpandFarmConfirm()
                    else -> buildStructureOnSpecificTile(target, placement.buildingType)
                }
            }
            is PlacementSelection.Move -> {
                handleMoveTileTap(target, placement.sourceTile)
            }
            is PlacementSelection.Demolish -> {
                openDemolishConfirm(target)
            }
        }
    }

    private fun handleMoveTileTap(target: FarmTile, sourceTile: FarmTile?) {
        if (sourceTile == null) {
            if (target.structure is TileStructure.Empty) {
                showToast("Tap a tile with a building or plot to move it!")
                return
            }
            _uiState.update {
                it.copy(
                    activePlacement = PlacementSelection.Move(sourceTile = target),
                    selectedTile = target,
                    toastMessage = "Selected tile (${target.x + 1}, ${target.y + 1}). Tap destination tile to move or swap!"
                )
            }
            return
        }

        if (sourceTile.x == target.x && sourceTile.y == target.y) {
            _uiState.update {
                it.copy(
                    activePlacement = PlacementSelection.Move(sourceTile = null),
                    toastMessage = "Selection cleared. Tap a tile to move!"
                )
            }
            return
        }

        moveOrSwapTiles(sourceTile, target)
    }

    fun moveOrSwapTiles(from: FarmTile, to: FarmTile) {
        val state = _uiState.value
        val currentFrom = state.farmGrid.getTile(from.x, from.y) ?: return
        val currentTo = state.farmGrid.getTile(to.x, to.y) ?: return
        if (currentFrom.structure is TileStructure.Empty) {
            showToast("Source tile is empty!")
            return
        }

        val swappedGrid = FarmGridConfig.refreshWateredState(
            state.farmGrid.swapTiles(currentFrom.x, currentFrom.y, currentTo.x, currentTo.y)
        )
        val wasSwap = currentTo.structure !is TileStructure.Empty

        _uiState.update {
            it.copy(
                farmGrid = swappedGrid,
                selectedTile = swappedGrid.getTile(currentTo.x, currentTo.y),
                activePlacement = PlacementSelection.Move(sourceTile = null),
                toastMessage = if (wasSwap) "Swapped tiles!" else "Moved tile!"
            )
        }
        saveNow()
    }

    private fun plantCropOnSpecificTile(target: FarmTile, crop: Crop) {
        val state = _uiState.value
        if (state.player.level < crop.unlockLevel) {
            showToast("Requires Level ${crop.unlockLevel}!")
            return
        }
        if (!state.player.canAfford(crop.seedCost)) {
            showToast("Not enough coins! ${crop.name} seeds cost ${crop.seedCost} 🪙.")
            return
        }

        val updatedGrid = FarmGridConfig.refreshWateredState(
            state.farmGrid.updateTile(target.x, target.y) { tile ->
                tile.copy(structure = TileStructure.CropPlot(crop = crop, growthProgressSec = 0f))
            }
        )

        _uiState.update { st ->
            st.copy(
                player = st.player.spendCoins(crop.seedCost),
                farmGrid = updatedGrid,
                dailyQuestBoard = applyCropPlantProgress(st.dailyQuestBoard, 1),
                selectedTile = updatedGrid.getTile(target.x, target.y),
                toastMessage = "Planted ${crop.name} (-${crop.seedCost} 🪙)!"
            )
        }
        saveNow()
    }

    private fun assignAnimalToSpecificTile(target: FarmTile, animal: Animal) {
        val state = _uiState.value
        if (state.player.level < animal.unlockLevel) {
            showToast("Requires Level ${animal.unlockLevel}!")
            return
        }
        if (!state.player.canAfford(animal.buyCost)) {
            showToast("Not enough coins! ${animal.name} costs ${animal.buyCost} 🪙.")
            return
        }

        val updatedGrid = state.farmGrid.updateTile(target.x, target.y) { tile ->
            tile.copy(structure = TileStructure.AnimalPen(animal = animal, produceProgressSec = 0f))
        }

        _uiState.update { st ->
            st.copy(
                player = st.player.spendCoins(animal.buyCost),
                farmGrid = updatedGrid,
                selectedTile = updatedGrid.getTile(target.x, target.y),
                toastMessage = "Bought ${animal.name} (-${animal.buyCost} 🪙)!"
            )
        }
        saveNow()
    }

    private fun buildStructureOnSpecificTile(target: FarmTile, buildingType: BuildingType) {
        val state = _uiState.value
        if (target.structure !is TileStructure.Empty) {
            showToast("Tile is not empty!")
            return
        }

        if (!state.player.canAfford(buildingType.cost)) {
            showToast("Not enough coins! Cost: ${buildingType.cost} 🪙")
            return
        }

        val newStructure: TileStructure = when (buildingType) {
            BuildingType.CROP_PLOT -> TileStructure.CropPlot()
            BuildingType.ANIMAL_PEN -> TileStructure.AnimalPen()
            BuildingType.SPRINKLER -> TileStructure.Sprinkler()
            BuildingType.SILO -> TileStructure.SiloBuilding(level = 1)
            BuildingType.FARM_EXPANSION, BuildingType.DEMOLISH -> TileStructure.Empty
        }

        val newPlayer = state.player.spendCoins(buildingType.cost)
        val updatedGrid = FarmGridConfig.refreshWateredState(
            state.farmGrid.updateTile(target.x, target.y) { it.copy(structure = newStructure) }
        )
        val updatedSilo = state.silo.withCapacity(updatedGrid.totalSiloCapacity())

        _uiState.update {
            it.copy(
                player = newPlayer,
                farmGrid = updatedGrid,
                silo = updatedSilo,
                selectedTile = updatedGrid.getTile(target.x, target.y),
                toastMessage = "Built ${buildingType.displayName} (-${buildingType.cost} 🪙)!"
            )
        }
        saveNow()
    }

    fun getEmptyCropPlotsCount(): Int {
        return _uiState.value.farmGrid.allTiles()
            .count { val struct = it.structure; struct is TileStructure.CropPlot && struct.crop == null }
    }

    fun getEmptyAnimalPensCount(): Int {
        return _uiState.value.farmGrid.allTiles()
            .count { val struct = it.structure; struct is TileStructure.AnimalPen && struct.animal == null }
    }

    fun getReadyHarvestItemsCount(): Int {
        return _uiState.value.farmGrid.allTiles()
            .count { tile ->
                when (val struct = tile.structure) {
                    is TileStructure.CropPlot -> struct.isReadyForHarvest
                    is TileStructure.AnimalPen -> struct.isReadyForHarvest
                    else -> false
                }
            }
    }

    fun openPlantPicker() {
        _uiState.update { it.copy(isPlantPickerOpen = true) }
    }

    fun closePlantPicker() {
        _uiState.update { it.copy(isPlantPickerOpen = false) }
    }

    fun openAnimalPicker() {
        _uiState.update { it.copy(isAnimalPickerOpen = true) }
    }

    fun closeAnimalPicker() {
        _uiState.update { it.copy(isAnimalPickerOpen = false) }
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

    fun openDailyQuestsDialog() {
        refreshDailyQuestsIfNeeded(saveOnRefresh = false)
        _uiState.update { it.copy(isDailyQuestsDialogOpen = true) }
    }

    fun closeDailyQuestsDialog() {
        _uiState.update { it.copy(isDailyQuestsDialogOpen = false) }
    }

    fun claimDailyQuest(questId: String) {
        val state = _uiState.value
        val quest = state.dailyQuestBoard.quests.firstOrNull { it.id == questId } ?: return
        if (!quest.canClaim) return

        val updatedBoard = state.dailyQuestBoard.updateQuests { q ->
            if (q.id == questId) q.markClaimed() else q
        }
        _uiState.update {
            it.copy(
                player = it.player.addCoins(quest.rewardCoins),
                dailyQuestBoard = updatedBoard,
                toastMessage = "Quest complete! Claimed +${quest.rewardCoins} 🪙!"
            )
        }
        saveNow()
    }

    fun claimAllCompletedDailyQuests() {
        val state = _uiState.value
        val claimable = state.dailyQuestBoard.quests.filter { it.canClaim }
        if (claimable.isEmpty()) return

        val totalReward = claimable.sumOf { it.rewardCoins }
        val updatedBoard = state.dailyQuestBoard.updateQuests { q ->
            if (q.canClaim) q.markClaimed() else q
        }
        _uiState.update {
            it.copy(
                player = it.player.addCoins(totalReward),
                dailyQuestBoard = updatedBoard,
                toastMessage = "Claimed ${claimable.size} daily quest(s) for +$totalReward 🪙!"
            )
        }
        saveNow()
    }

    private fun applyCropPlantProgress(board: DailyQuestBoard, count: Int): DailyQuestBoard {
        if (count <= 0) return board
        return board.updateQuests { q ->
            if (q.type == DailyQuestType.PLANT_CROPS) q.withAddedProgress(count) else q
        }
    }

    private fun applyHarvestProgress(
        board: DailyQuestBoard,
        harvestedCropsById: Map<String, Int>,
        harvestedAnimalProducts: Int
    ): DailyQuestBoard {
        val totalCrops = harvestedCropsById.values.sum()
        if (totalCrops <= 0 && harvestedAnimalProducts <= 0) return board
        return board.updateQuests { q ->
            when (q.type) {
                DailyQuestType.HARVEST_CROPS -> q.withAddedProgress(totalCrops)
                DailyQuestType.HARVEST_SPECIFIC_CROP -> {
                    val specificCount = q.targetItemId?.let { harvestedCropsById[it] } ?: 0
                    q.withAddedProgress(specificCount)
                }
                DailyQuestType.HARVEST_ANIMAL_PRODUCTS -> q.withAddedProgress(harvestedAnimalProducts)
                else -> q
            }
        }
    }

    private fun applySellProgress(
        board: DailyQuestBoard,
        itemsSold: Int,
        coinsEarned: Long
    ): DailyQuestBoard {
        if (itemsSold <= 0 && coinsEarned <= 0L) return board
        val coinsDelta = coinsEarned.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        return board.updateQuests { q ->
            when (q.type) {
                DailyQuestType.SELL_ITEMS -> q.withAddedProgress(itemsSold)
                DailyQuestType.EARN_COINS -> q.withAddedProgress(coinsDelta)
                else -> q
            }
        }
    }

    fun closePrestigeDialog() {
        _uiState.update { it.copy(isPrestigeDialogOpen = false) }
    }

    fun openExpandFarmConfirm() {
        val grid = _uiState.value.farmGrid
        if (!grid.canExpand) {
            showToast("Farm is already at maximum size (${grid.size}x${grid.size})!")
            return
        }
        _uiState.update {
            it.copy(
                isBuildMenuOpen = false,
                isExpandConfirmOpen = true
            )
        }
    }

    fun dismissExpandFarmConfirm() {
        _uiState.update { it.copy(isExpandConfirmOpen = false) }
    }

    fun confirmExpandFarm() {
        val state = _uiState.value
        val grid = state.farmGrid
        if (!grid.canExpand) {
            _uiState.update {
                it.copy(
                    isExpandConfirmOpen = false,
                    toastMessage = "Farm is already at maximum size (${grid.size}x${grid.size})!"
                )
            }
            return
        }

        val cost = grid.nextExpansionCost
        if (!state.player.canAfford(cost)) {
            showToast("Need $cost coins to expand farm to ${grid.nextSize}x${grid.nextSize}!")
            return
        }

        val expandedGrid = FarmGridConfig.refreshWateredState(grid.expand())
        val newPlayer = state.player.spendCoins(cost)

        _uiState.update {
            it.copy(
                player = newPlayer,
                farmGrid = expandedGrid,
                selectedTile = null,
                activePlacement = null,
                isExpandConfirmOpen = false,
                toastMessage = "Expanded farm to ${expandedGrid.size}x${expandedGrid.size} (+1 tile in all directions)!"
            )
        }
        saveNow()
    }

    fun plantCrop(crop: Crop) {
        val state = _uiState.value
        if (state.player.level < crop.unlockLevel) {
            showToast("Requires Level ${crop.unlockLevel}!")
            return
        }
        if (!state.player.canAfford(crop.seedCost)) {
            showToast("Not enough coins! ${crop.name} seeds cost ${crop.seedCost} 🪙.")
            return
        }

        val target = state.farmGrid.allTiles().firstOrNull {
            val struct = it.structure
            struct is TileStructure.CropPlot && struct.crop == null
        }

        if (target == null) {
            showToast("No empty crop plots available!")
            return
        }

        plantCropOnSpecificTile(target, crop)
    }

    fun plantAllCrops(crop: Crop) {
        val state = _uiState.value
        if (state.player.level < crop.unlockLevel) {
            showToast("Requires Level ${crop.unlockLevel}!")
            return
        }

        val emptyPlotsCount = getEmptyCropPlotsCount()
        if (emptyPlotsCount == 0) {
            showToast("No empty crop plots available to plant!")
            return
        }

        if (!state.player.canAfford(crop.seedCost)) {
            showToast("Not enough coins! ${crop.name} seeds cost ${crop.seedCost} 🪙 each.")
            return
        }

        var remainingCoins = state.player.coins
        var plantedCount = 0
        val updatedTiles = state.farmGrid.tiles.map { row ->
            row.map { tile ->
                val struct = tile.structure
                if (struct is TileStructure.CropPlot && struct.crop == null && remainingCoins >= crop.seedCost) {
                    remainingCoins -= crop.seedCost
                    plantedCount++
                    tile.copy(structure = TileStructure.CropPlot(crop = crop, growthProgressSec = 0f))
                } else tile
            }
        }

        val totalCost = plantedCount * crop.seedCost
        val updatedGrid = FarmGridConfig.refreshWateredState(state.farmGrid.copy(tiles = updatedTiles))
        val remainingEmptyPlots = updatedGrid.allTiles().count {
            val struct = it.structure
            struct is TileStructure.CropPlot && struct.crop == null
        }

        _uiState.update { st ->
            st.copy(
                player = st.player.spendCoins(totalCost),
                farmGrid = updatedGrid,
                dailyQuestBoard = applyCropPlantProgress(st.dailyQuestBoard, plantedCount),
                isPlantPickerOpen = st.isPlantPickerOpen && remainingEmptyPlots > 0,
                toastMessage = "Planted $plantedCount x ${crop.name} (-$totalCost 🪙)!"
            )
        }
        saveNow()
    }

    fun assignAnimal(animal: Animal) {
        val state = _uiState.value
        if (state.player.level < animal.unlockLevel) {
            showToast("Requires Level ${animal.unlockLevel}!")
            return
        }
        if (!state.player.canAfford(animal.buyCost)) {
            showToast("Not enough coins! ${animal.name} costs ${animal.buyCost} 🪙.")
            return
        }

        val target = state.farmGrid.allTiles().firstOrNull {
            val struct = it.structure
            struct is TileStructure.AnimalPen && struct.animal == null
        }

        if (target == null) {
            showToast("No empty animal pens available!")
            return
        }

        assignAnimalToSpecificTile(target, animal)
    }

    fun assignAllAnimals(animal: Animal) {
        val state = _uiState.value
        if (state.player.level < animal.unlockLevel) {
            showToast("Requires Level ${animal.unlockLevel}!")
            return
        }

        val emptyPensCount = getEmptyAnimalPensCount()
        if (emptyPensCount == 0) {
            showToast("No empty animal pens available!")
            return
        }

        if (!state.player.canAfford(animal.buyCost)) {
            showToast("Not enough coins! ${animal.name} costs ${animal.buyCost} 🪙 each.")
            return
        }

        var remainingCoins = state.player.coins
        var addedCount = 0
        val updatedTiles = state.farmGrid.tiles.map { row ->
            row.map { tile ->
                val struct = tile.structure
                if (struct is TileStructure.AnimalPen && struct.animal == null && remainingCoins >= animal.buyCost) {
                    remainingCoins -= animal.buyCost
                    addedCount++
                    tile.copy(structure = TileStructure.AnimalPen(animal = animal, produceProgressSec = 0f))
                } else tile
            }
        }

        val totalCost = addedCount * animal.buyCost
        val updatedGrid = state.farmGrid.copy(tiles = updatedTiles)
        val remainingEmptyPens = updatedGrid.allTiles().count {
            val struct = it.structure
            struct is TileStructure.AnimalPen && struct.animal == null
        }

        _uiState.update { st ->
            st.copy(
                player = st.player.spendCoins(totalCost),
                farmGrid = updatedGrid,
                isAnimalPickerOpen = st.isAnimalPickerOpen && remainingEmptyPens > 0,
                toastMessage = "Bought $addedCount x ${animal.name} (-$totalCost 🪙)!"
            )
        }
        saveNow()
    }

    fun harvestAllReady() {
        val state = _uiState.value
        val readyTiles = state.farmGrid.allTiles().filter { tile ->
            when (val struct = tile.structure) {
                is TileStructure.CropPlot -> struct.isReadyForHarvest
                is TileStructure.AnimalPen -> struct.isReadyForHarvest
                else -> false
            }
        }

        if (readyTiles.isEmpty()) {
            showToast("No crops or animal products ready for harvest!")
            return
        }

        if (state.silo.maxCapacity <= 0) {
            showToast("Build a Silo first to store harvested items!")
            return
        }

        var currentSilo = state.silo
        var currentPlayer = state.player
        var harvestedCount = 0
        val harvestedCropsById = mutableMapOf<String, Int>()
        var harvestedAnimalProducts = 0

        val updatedTiles = state.farmGrid.tiles.map { row ->
            row.map { tile ->
                when (val struct = tile.structure) {
                    is TileStructure.CropPlot -> {
                        val crop = struct.crop
                        if (crop != null && struct.isReadyForHarvest) {
                            if (currentSilo.canStore(1)) {
                                currentSilo = currentSilo.addItem(crop.id, 1)
                                currentPlayer = currentPlayer.addXp(crop.xpReward)
                                harvestedCount++
                                harvestedCropsById[crop.id] = (harvestedCropsById[crop.id] ?: 0) + 1
                                tile.copy(structure = TileStructure.CropPlot(crop = null, growthProgressSec = 0f, isWatered = struct.isWatered))
                            } else tile
                        } else tile
                    }
                    is TileStructure.AnimalPen -> {
                        val animal = struct.animal
                        if (animal != null && struct.isReadyForHarvest) {
                            if (currentSilo.canStore(1)) {
                                currentSilo = currentSilo.addItem(animal.id, 1)
                                currentPlayer = currentPlayer.addXp(animal.xpReward)
                                harvestedCount++
                                harvestedAnimalProducts++
                                tile.copy(structure = struct.copy(produceProgressSec = 0f))
                            } else tile
                        } else tile
                    }
                    else -> tile
                }
            }
        }

        if (harvestedCount == 0 && !currentSilo.canStore(1)) {
            showToast("Silo is full! Upgrade a Silo, build another Silo, or sell items.")
            return
        }

        _uiState.update {
            it.copy(
                farmGrid = it.farmGrid.copy(tiles = updatedTiles),
                silo = currentSilo,
                player = currentPlayer,
                dailyQuestBoard = applyHarvestProgress(
                    it.dailyQuestBoard,
                    harvestedCropsById = harvestedCropsById,
                    harvestedAnimalProducts = harvestedAnimalProducts
                ),
                toastMessage = "Harvested $harvestedCount item(s) into Silo!"
            )
        }
        saveNow()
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
                if (state.silo.maxCapacity <= 0) {
                    showToast("Build a Silo first to store harvested items!")
                    return
                }
                if (!state.silo.canStore(1)) {
                    showToast("Silo is full! Upgrade a Silo, build another Silo, or sell items.")
                    return
                }

                val newSilo = state.silo.addItem(crop.id, 1)
                val newPlayer = state.player.addXp(crop.xpReward)
                val updatedGrid = state.farmGrid.updateTile(tile.x, tile.y) { t ->
                    t.copy(structure = TileStructure.CropPlot(crop = null, growthProgressSec = 0f, isWatered = struct.isWatered))
                }

                _uiState.update {
                    it.copy(
                        farmGrid = updatedGrid,
                        silo = newSilo,
                        player = newPlayer,
                        dailyQuestBoard = applyHarvestProgress(
                            it.dailyQuestBoard,
                            harvestedCropsById = mapOf(crop.id to 1),
                            harvestedAnimalProducts = 0
                        ),
                        selectedTile = updatedGrid.getTile(tile.x, tile.y),
                        toastMessage = "Harvested ${crop.name}! Stored in Silo."
                    )
                }
                saveNow()
            }
            is TileStructure.AnimalPen -> {
                val animal = struct.animal ?: return
                if (struct.produceProgressSec < animal.produceTimeSeconds) {
                    showToast("${animal.name} hasn't produced yet!")
                    return
                }
                if (state.silo.maxCapacity <= 0) {
                    showToast("Build a Silo first to store harvested items!")
                    return
                }
                if (!state.silo.canStore(1)) {
                    showToast("Silo is full! Upgrade a Silo, build another Silo, or sell items.")
                    return
                }

                val newSilo = state.silo.addItem(animal.id, 1)
                val newPlayer = state.player.addXp(animal.xpReward)
                val updatedGrid = state.farmGrid.updateTile(tile.x, tile.y) { t ->
                    t.copy(structure = struct.copy(produceProgressSec = 0f))
                }

                _uiState.update {
                    it.copy(
                        farmGrid = updatedGrid,
                        silo = newSilo,
                        player = newPlayer,
                        dailyQuestBoard = applyHarvestProgress(
                            it.dailyQuestBoard,
                            harvestedCropsById = emptyMap(),
                            harvestedAnimalProducts = 1
                        ),
                        selectedTile = updatedGrid.getTile(tile.x, tile.y),
                        toastMessage = "Harvested ${animal.productName}! Stored in Silo."
                    )
                }
                saveNow()
            }
            else -> {}
        }
    }

    fun upgradeSiloAt(x: Int, y: Int) {
        val state = _uiState.value
        val tile = state.farmGrid.getTile(x, y) ?: return
        val siloStruct = tile.structure as? TileStructure.SiloBuilding ?: return

        if (siloStruct.isMaxLevel) {
            showToast("This Silo is already at Max Level (${SiloConfig.MAX_LEVEL})!")
            return
        }

        val cost = siloStruct.upgradeCost ?: return
        if (!state.player.canAfford(cost)) {
            showToast("Need $cost coins to upgrade Silo to Level ${siloStruct.level + 1}!")
            return
        }

        val upgradedSilo = siloStruct.copy(level = siloStruct.level + 1)
        val updatedGrid = state.farmGrid.updateTile(x, y) { it.copy(structure = upgradedSilo) }
        val updatedTotalSilo = state.silo.withCapacity(updatedGrid.totalSiloCapacity())

        _uiState.update {
            it.copy(
                player = it.player.spendCoins(cost),
                farmGrid = updatedGrid,
                silo = updatedTotalSilo,
                selectedTile = updatedGrid.getTile(x, y),
                toastMessage = "Upgraded Silo to Level ${upgradedSilo.level}/${SiloConfig.MAX_LEVEL} (Total Capacity: ${updatedTotalSilo.maxCapacity})!"
            )
        }
        saveNow()
    }

    fun openDemolishConfirm(tile: FarmTile) {
        if (tile.structure is TileStructure.Empty) {
            showToast("Tile is already empty!")
            return
        }
        _uiState.update { it.copy(demolishTargetTile = tile) }
    }

    fun dismissDemolishConfirm() {
        _uiState.update { it.copy(demolishTargetTile = null) }
    }

    fun confirmDemolish() {
        val state = _uiState.value
        val target = state.demolishTargetTile ?: return

        val updatedGrid = FarmGridConfig.refreshWateredState(
            state.farmGrid.updateTile(target.x, target.y) { it.copy(structure = TileStructure.Empty) }
        )

        val remainingCapacity = updatedGrid.totalSiloCapacity()
        if (target.structure is TileStructure.SiloBuilding && remainingCapacity < state.silo.totalItems) {
            _uiState.update {
                it.copy(
                    demolishTargetTile = null,
                    toastMessage = "Sell stored items first! Remaining Silo capacity ($remainingCapacity) is below stored items (${state.silo.totalItems})."
                )
            }
            return
        }

        val refundAmount = FarmGridConfig.getDemolishRefund(target.structure)
        val newPlayer = state.player.addCoins(refundAmount)
        val updatedSilo = state.silo.withCapacity(remainingCapacity)

        _uiState.update {
            it.copy(
                player = newPlayer,
                farmGrid = updatedGrid,
                silo = updatedSilo,
                demolishTargetTile = null,
                activePlacement = null,
                toastMessage = "Demolished structure! Refunded $refundAmount coins (50%)."
            )
        }
        saveNow()
    }

    fun openBackupDialog() {
        _uiState.update { it.copy(isBackupDialogOpen = true) }
    }

    fun closeBackupDialog() {
        _uiState.update { it.copy(isBackupDialogOpen = false) }
    }

    fun exportFarmBackupToFile() {
        val state = _uiState.value
        val payload = LocalSaveBackupManager.exportSaveToFile(state)
        _uiState.update {
            it.copy(
                backupPayloadCode = payload,
                toastMessage = "Farm progress saved to local backup file!"
            )
        }
    }

    fun importFarmBackupFromFile() {
        val result = LocalSaveBackupManager.importSaveFromFile()
        if (result.isFailure) {
            val err = result.exceptionOrNull()?.message ?: "Failed to import backup file!"
            showToast(err)
            return
        }
        val restoredState = result.getOrThrow()
        _uiState.update {
            restoredState.copy(
                isBackupDialogOpen = false,
                toastMessage = "Farm progress restored from local backup file!"
            )
        }
        refreshDailyQuestsIfNeeded(saveOnRefresh = false)
        saveNow()
    }

    fun importFarmBackupFromPayload(payloadText: String) {
        val result = LocalSaveBackupManager.importSaveFromPayload(payloadText)
        if (result.isFailure) {
            val err = result.exceptionOrNull()?.message ?: "Invalid backup code payload!"
            showToast(err)
            return
        }
        val restoredState = result.getOrThrow()
        _uiState.update {
            restoredState.copy(
                isBackupDialogOpen = false,
                toastMessage = "Farm progress restored from backup code!"
            )
        }
        refreshDailyQuestsIfNeeded(saveOnRefresh = false)
        saveNow()
    }

    fun openLocalResetConfirm() {
        _uiState.update { it.copy(isLocalResetConfirmOpen = true) }
    }

    fun dismissLocalResetConfirm() {
        _uiState.update { it.copy(isLocalResetConfirmOpen = false) }
    }

    fun confirmResetLocalFarm() {
        val defaultState = LocalSaveBackupManager.createDefaultInitialState().copy(
            dailyQuestBoard = DailyQuestGenerator.generateForDay(
                dateKey = dateProvider(),
                player = Player(coins = FarmGridConfig.STARTING_COINS, xp = 0, level = 0)
            ),
            isLocalResetConfirmOpen = false,
            isBackupDialogOpen = false,
            toastMessage = "Local farm has been reset to a blank starter farm!"
        )
        _uiState.value = defaultState
        saveNow()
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
            newPlayer = newPlayer.incrementCropsSold(actualQuantity, crop.tier)
        }

        val itemName = crop?.name ?: animal?.productName ?: "Item"
        val bonusText = if (isSeasonalBonus) " (2x Seasonal Bonus!)" else ""

        _uiState.update {
            it.copy(
                silo = newSilo,
                player = newPlayer,
                dailyQuestBoard = applySellProgress(it.dailyQuestBoard, actualQuantity, totalEarned),
                toastMessage = "Sold $actualQuantity x $itemName for $totalEarned coins$bonusText"
            )
        }
        saveNow()
    }

    fun sellAllSilo() {
        val state = _uiState.value
        if (state.silo.storage.isEmpty()) {
            showToast("Silo is empty!")
            return
        }

        var totalCoins = 0L
        var totalItemsSold = 0
        var newPlayer = state.player
        for ((itemId, qty) in state.silo.storage) {
            val crop = CropCatalog.getCropById(itemId)
            val animal = AnimalCatalog.getAnimalById(itemId)
            val basePrice = crop?.baseSellPrice ?: animal?.baseSellPrice ?: 10
            val isSeasonal = crop != null && state.seasonalBonusCrops.contains(crop.id)
            val seasonalMultiplier = if (isSeasonal) 2f else 1f
            val sellMultiplier = if (crop != null) state.player.cropSellBonusMultiplier else 1.0f
            val unitPrice = (basePrice * seasonalMultiplier * sellMultiplier).toLong().coerceAtLeast(1L)
            totalCoins += unitPrice * qty
            totalItemsSold += qty
            if (crop != null) {
                newPlayer = newPlayer.incrementCropsSold(qty, crop.tier)
            }
        }

        val newSilo = state.silo.clearAll()
        newPlayer = newPlayer.addCoins(totalCoins)

        _uiState.update {
            it.copy(
                silo = newSilo,
                player = newPlayer,
                dailyQuestBoard = applySellProgress(it.dailyQuestBoard, totalItemsSold, totalCoins),
                toastMessage = "Sold all Silo inventory for $totalCoins coins!"
            )
        }
        saveNow()
    }

    fun performTierLevelUp() {
        val state = _uiState.value
        val player = state.player
        val reqs = PrestigeRequirements.forTier(player.tier)

        if (!reqs.isMet(player, state.farmGrid.expansionLevel)) {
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
        saveNow()
    }

    fun processOfflineTime(lastTimestampMillis: Long, currentTimestampMillis: Long) {
        if (lastTimestampMillis <= 0L) return
        val elapsedSec = ((currentTimestampMillis - lastTimestampMillis) / 1000L).toInt()
        if (elapsedSec < 5) return // Ignore trivial deltas

        val state = _uiState.value
        val result = OfflineProgressManager.processOfflineTime(
            initialFarmGrid = state.farmGrid,
            initialSeason = state.season,
            initialSeasonTimerSec = state.seasonTimerSeconds,
            initialBonusCrops = state.seasonalBonusCrops,
            initialSilo = state.silo,
            elapsedSeconds = elapsedSec,
            speedBonusMultiplier = state.player.speedBonusMultiplier
        )

        _uiState.update {
            it.copy(
                farmGrid = result.finalFarmGrid,
                season = result.finalSeason,
                seasonTimerSeconds = result.finalSeasonTimerSec,
                seasonalBonusCrops = result.finalBonusCrops,
                silo = result.finalSilo,
                offlineWelcomeResult = result
            )
        }
        saveNow()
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
