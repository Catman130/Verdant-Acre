package com.example.verdantacre.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.verdantacre.game.BuildingType
import com.example.verdantacre.game.GameViewModel
import com.example.verdantacre.model.*
import kotlin.math.abs
import kotlin.math.pow

@Composable
fun FarmScreen(viewModel: GameViewModel) {
    val state by viewModel.uiState.collectAsState()

    val moveSourceTile = (state.activePlacement as? PlacementSelection.Move)?.sourceTile

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            FarmTopBar(
                player = state.player,
                season = state.season,
                seasonTimerSec = state.seasonTimerSeconds,
                seasonalBonusCrops = state.seasonalBonusCrops,
                silo = state.silo,
                unclaimedQuestsCount = state.dailyQuestBoard.unclaimedCompletedCount,
                onOpenQuests = { viewModel.openDailyQuestsDialog() },
                onOpenSilo = { viewModel.openSiloDialog() },
                onOpenPrestige = { viewModel.openPrestigeDialog() },
                onOpenBackup = { viewModel.openBackupDialog() }
            )
        },
        bottomBar = {
            FarmBottomActionBar(
                emptyCropPlotsCount = viewModel.getEmptyCropPlotsCount(),
                emptyAnimalPensCount = viewModel.getEmptyAnimalPensCount(),
                readyHarvestCount = viewModel.getReadyHarvestItemsCount(),
                isMoveActive = state.activePlacement is PlacementSelection.Move,
                canExpand = state.farmGrid.canExpand,
                onPlantClick = { viewModel.openPlantPicker() },
                onAddAnimalClick = { viewModel.openAnimalPicker() },
                onHarvestAllClick = { viewModel.harvestAllReady() },
                onBuildClick = { viewModel.openBuildMenu() },
                onMoveClick = {
                    if (state.activePlacement is PlacementSelection.Move) {
                        viewModel.cancelPlacementMode()
                    } else {
                        viewModel.enterPlacementMode(PlacementSelection.Move())
                    }
                },
                onExpandClick = { viewModel.openExpandFarmConfirm() }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(Color(0xFFE8F5E9))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Active Placement / Move Mode Banner
                state.activePlacement?.let { placement ->
                    val bannerColor = if (placement is PlacementSelection.Move) {
                        Color(0xFF0277BD)
                    } else {
                        Color(0xFFFF6D00)
                    }
                    Surface(
                        color = bannerColor,
                        contentColor = Color.White,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val targetingText = when (placement) {
                                is PlacementSelection.PlantCrop ->
                                    "🎯 Plant ${placement.crop.name} (${placement.crop.seedCost} 🪙) - Tap an empty plot!"
                                is PlacementSelection.AddAnimal ->
                                    "🎯 Buy ${placement.animal.name} (${placement.animal.buyCost} 🪙) - Tap an empty pen!"
                                is PlacementSelection.Build ->
                                    "🎯 Build ${placement.buildingType.displayName} (${placement.buildingType.cost} 🪙) - Tap an empty tile!"
                                is PlacementSelection.Move -> {
                                    val src = placement.sourceTile
                                    if (src == null) {
                                        "↔️ Move Mode: Tap a tile with a building or plot to move it!"
                                    } else {
                                        "↔️ Moving tile (${src.x + 1},${src.y + 1}) — Tap destination tile to move or swap!"
                                    }
                                }
                                is PlacementSelection.Demolish ->
                                    "🎯 Demolish - Tap a tile for 50% refund!"
                            }

                            Text(
                                text = targetingText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f)
                            )

                            TextButton(
                                onClick = { viewModel.cancelPlacementMode() },
                                colors = ButtonDefaults.textButtonColors(contentColor = Color.White)
                            ) {
                                Text("Cancel ❌", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Single Interactive Zoomable & Pannable Farm Map
                FarmMapViewport(
                    farmGrid = state.farmGrid,
                    selectedTile = state.selectedTile,
                    moveSourceTile = moveSourceTile,
                    seasonalBonusCrops = state.seasonalBonusCrops,
                    onTileClick = { tile -> viewModel.onTileClick(tile) },
                    onDismissSprinklerHighlight = { viewModel.clearSelectedTile() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }

            // Toast Message
            state.toastMessage?.let { toast ->
                Snackbar(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp),
                    action = {
                        TextButton(onClick = { viewModel.clearToast() }) {
                            Text("OK", color = Color.White)
                        }
                    },
                    containerColor = Color(0xFF1B5E20)
                ) {
                    Text(text = toast, color = Color.White)
                }
            }
        }
    }

    // Modal Bottom Sheets & Dialogs
    if (state.isPlantPickerOpen) {
        CropPickerBottomSheet(
            player = state.player,
            emptyPlotsCount = viewModel.getEmptyCropPlotsCount(),
            seasonalBonusCrops = state.seasonalBonusCrops,
            onDismiss = { viewModel.closePlantPicker() },
            onPlaceCropOnTile = { crop -> viewModel.enterPlacementMode(PlacementSelection.PlantCrop(crop)) },
            onPlantAllCrops = { crop -> viewModel.plantAllCrops(crop) }
        )
    }

    if (state.isAnimalPickerOpen) {
        AnimalPickerBottomSheet(
            playerLevel = state.player.level,
            playerCoins = state.player.coins,
            emptyPensCount = viewModel.getEmptyAnimalPensCount(),
            onDismiss = { viewModel.closeAnimalPicker() },
            onPlaceAnimalOnTile = { animal -> viewModel.enterPlacementMode(PlacementSelection.AddAnimal(animal)) },
            onAddAllAnimals = { animal -> viewModel.assignAllAnimals(animal) }
        )
    }

    if (state.isBuildMenuOpen) {
        BuildMenuBottomSheet(
            playerCoins = state.player.coins,
            farmExpansionCost = state.farmGrid.nextExpansionCost,
            canExpandFarm = state.farmGrid.canExpand,
            onDismiss = { viewModel.closeBuildMenu() },
            onBuildSelected = { buildingType ->
                when (buildingType) {
                    BuildingType.DEMOLISH -> viewModel.enterPlacementMode(PlacementSelection.Demolish)
                    BuildingType.FARM_EXPANSION -> viewModel.openExpandFarmConfirm()
                    else -> viewModel.enterPlacementMode(PlacementSelection.Build(buildingType))
                }
            }
        )
    }

    if (state.isSiloDialogOpen) {
        SiloDialog(
            silo = state.silo,
            siloTiles = state.farmGrid.siloTiles(),
            playerCoins = state.player.coins,
            seasonalBonusCrops = state.seasonalBonusCrops,
            onDismiss = { viewModel.closeSiloDialog() },
            onSellItem = { itemId, qty -> viewModel.sellSiloItem(itemId, qty) },
            onSellAll = { viewModel.sellAllSilo() },
            onUpgradeSiloAt = { x, y -> viewModel.upgradeSiloAt(x, y) }
        )
    }

    if (state.isPrestigeDialogOpen) {
        PrestigeDialog(
            player = state.player,
            farmGrid = state.farmGrid,
            onDismiss = { viewModel.closePrestigeDialog() },
            onLevelUpTier = { viewModel.performTierLevelUp() }
        )
    }

    if (state.isDailyQuestsDialogOpen) {
        DailyQuestsDialog(
            questBoard = state.dailyQuestBoard,
            onDismiss = { viewModel.closeDailyQuestsDialog() },
            onClaimQuest = { questId -> viewModel.claimDailyQuest(questId) },
            onClaimAll = { viewModel.claimAllCompletedDailyQuests() }
        )
    }

    if (state.isExpandConfirmOpen) {
        ExpandFarmConfirmDialog(
            farmGrid = state.farmGrid,
            playerCoins = state.player.coins,
            onDismiss = { viewModel.dismissExpandFarmConfirm() },
            onConfirmExpand = { viewModel.confirmExpandFarm() }
        )
    }

    if (state.isBackupDialogOpen) {
        SaveFileBackupDialog(
            currentBackupPayload = state.backupPayloadCode,
            onDismiss = { viewModel.closeBackupDialog() },
            onExportToFile = { viewModel.exportFarmBackupToFile() },
            onImportFromFile = { viewModel.importFarmBackupFromFile() },
            onImportFromPayload = { payload -> viewModel.importFarmBackupFromPayload(payload) },
            onOpenResetConfirm = { viewModel.openLocalResetConfirm() }
        )
    }

    state.demolishTargetTile?.let { target ->
        DemolishConfirmDialog(
            targetTile = target,
            onDismiss = { viewModel.dismissDemolishConfirm() },
            onConfirmDemolish = { viewModel.confirmDemolish() }
        )
    }

    if (state.isLocalResetConfirmOpen) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissLocalResetConfirm() },
            title = { Text("⚠️ Reset Local Farm?", fontWeight = FontWeight.Bold, color = Color.Red) },
            text = { Text("Are you sure you want to reset your local farm? You will start fresh with a blank farm and ${FarmGridConfig.STARTING_COINS} coins!") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.dismissLocalResetConfirm()
                        viewModel.confirmResetLocalFarm()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                ) {
                    Text("Reset Farm", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { viewModel.dismissLocalResetConfirm() }) {
                    Text("Cancel")
                }
            }
        )
    }

    state.offlineWelcomeResult?.let { result ->
        OfflineWelcomeDialog(
            result = result,
            onDismiss = { viewModel.dismissOfflineWelcome() }
        )
    }
}

@Composable
private fun FarmMapViewport(
    farmGrid: FarmGrid,
    selectedTile: FarmTile?,
    moveSourceTile: FarmTile?,
    seasonalBonusCrops: Set<String>,
    onTileClick: (FarmTile) -> Unit,
    onDismissSprinklerHighlight: () -> Unit,
    modifier: Modifier = Modifier
) {
    var zoom by remember { mutableStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }

    val minZoom = 0.45f
    val maxZoom = 2.5f

    fun clampOffset(offset: Offset, currentZoom: Float): Offset {
        val maxPan = (farmGrid.size * 70f * currentZoom).coerceAtLeast(300f)
        return Offset(
            x = offset.x.coerceIn(-maxPan, maxPan),
            y = offset.y.coerceIn(-maxPan, maxPan)
        )
    }

    fun applyZoomAroundPoint(
        zoomChange: Float,
        focalPoint: Offset,
        panChange: Offset = Offset.Zero
    ) {
        val oldZoom = zoom
        val newZoom = (oldZoom * zoomChange).coerceIn(minZoom, maxZoom)
        val effectiveRatio = newZoom / oldZoom
        val center = Offset(viewportSize.width / 2f, viewportSize.height / 2f)
        val focalRelativeToCenter = if (viewportSize != IntSize.Zero) focalPoint - center else Offset.Zero
        val nextPan = (panOffset * effectiveRatio) +
                (focalRelativeToCenter * (1f - effectiveRatio)) +
                panChange
        zoom = newZoom
        panOffset = clampOffset(nextPan, newZoom)
    }

    Box(
        modifier = modifier
            .clipToBounds()
            .onSizeChanged { viewportSize = it }
    ) {
        // Interactive Map Surface (handles pinch-to-zoom, drag-pan, and mouse scroll-wheel zoom)
        Box(
            modifier = Modifier
                .fillMaxSize()
                // Mouse scroll-wheel zoom (Desktop / Web / external mouse)
                .pointerInput(farmGrid.size) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            if (event.type == PointerEventType.Scroll) {
                                val scrollY = event.changes.fold(0f) { acc, change -> acc + change.scrollDelta.y }
                                if (scrollY != 0f) {
                                    val zoomFactor = 0.88f.pow(scrollY.coerceIn(-3f, 3f))
                                    val pointerPos = event.changes.firstOrNull()?.position
                                        ?: Offset(viewportSize.width / 2f, viewportSize.height / 2f)
                                    applyZoomAroundPoint(zoomChange = zoomFactor, focalPoint = pointerPos)
                                    event.changes.forEach { it.consume() }
                                }
                            }
                        }
                    }
                }
                // Two-finger pinch-to-zoom & drag-pan (Phone / Touch / Trackpad)
                .pointerInput(farmGrid.size) {
                    val touchSlop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        var zoomAccum = 1f
                        var panAccum = Offset.Zero
                        var pastTouchSlop = false

                        do {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val canceled = event.changes.any { it.isConsumed }
                            if (!canceled) {
                                val pressedCount = event.changes.count { it.pressed }
                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()

                                if (!pastTouchSlop) {
                                    zoomAccum *= zoomChange
                                    panAccum += panChange
                                    val centroidSize = if (pressedCount >= 2) {
                                        abs(1f - zoomAccum) * 100f
                                    } else 0f
                                    if (pressedCount >= 2 || panAccum.getDistance() > touchSlop || centroidSize > touchSlop) {
                                        pastTouchSlop = true
                                    }
                                }

                                if (pastTouchSlop) {
                                    val centroid = event.calculateCentroid(useCurrent = true)
                                    val effectiveZoom = if (pressedCount >= 2 && zoomChange != 1f) zoomChange else 1f
                                    if (effectiveZoom != 1f || panChange != Offset.Zero) {
                                        val focal = if (centroid != Offset.Unspecified) {
                                            centroid
                                        } else {
                                            Offset(viewportSize.width / 2f, viewportSize.height / 2f)
                                        }
                                        applyZoomAroundPoint(
                                            zoomChange = effectiveZoom,
                                            focalPoint = focal,
                                            panChange = panChange
                                        )
                                    }
                                    event.changes.forEach { it.consume() }
                                }
                            }
                        } while (event.changes.any { it.pressed })
                    }
                }
        ) {
        val selectedSprinkler = selectedTile?.takeIf { it.structure is TileStructure.Sprinkler }
        val sprinklerAffectedCoords = remember(farmGrid, selectedSprinkler) {
            if (selectedSprinkler != null) {
                FarmGridConfig.getSprinklerAffectedCoordinates(farmGrid, selectedSprinkler)
            } else {
                emptySet()
            }
        }

        // Transformed Farm Grid Canvas
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = zoom,
                        scaleY = zoom,
                        translationX = panOffset.x,
                        translationY = panOffset.y
                    ),
                contentAlignment = Alignment.Center
            ) {
                SingleFarmGridCard(
                    farmGrid = farmGrid,
                    selectedTile = selectedTile,
                    moveSourceTile = moveSourceTile,
                    sprinklerAffectedCoords = sprinklerAffectedCoords,
                    seasonalBonusCrops = seasonalBonusCrops,
                    onTileClick = onTileClick
                )
            }
        }

        // Farm Size Badge (Top-Start)
        Surface(
            color = Color(0xDD1B5E20),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
        ) {
            Text(
                text = "🌿 Farm ${farmGrid.size}×${farmGrid.size} (${farmGrid.totalTiles} tiles)",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }

        // Sprinkler Affected Area Info Pill (Top-End) when a sprinkler is clicked
        val activeSprinklerStruct = selectedTile?.structure as? TileStructure.Sprinkler
        if (activeSprinklerStruct != null) {
            val span = (activeSprinklerStruct.range * 2) + 1
            val wateredCount = FarmGridConfig.getSprinklerAffectedCoordinates(farmGrid, selectedTile).size - 1
            Surface(
                color = Color(0xE60277BD),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .clickable(onClick = onDismissSprinklerHighlight)
            ) {
                Text(
                    text = "🚰 Sprinkler ${span}×${span} ($wateredCount tiles • 2x speed) ✕",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun SingleFarmGridCard(
    farmGrid: FarmGrid,
    selectedTile: FarmTile?,
    moveSourceTile: FarmTile?,
    sprinklerAffectedCoords: Set<Pair<Int, Int>>,
    seasonalBonusCrops: Set<String>,
    onTileClick: (FarmTile) -> Unit
) {
    Card(
        modifier = Modifier
            .wrapContentSize()
            .border(
                width = 3.dp,
                color = Color(0xFF2E7D32),
                shape = RoundedCornerShape(12.dp)
            ),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFDCEDC8))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            farmGrid.tiles.forEach { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    row.forEach { tile ->
                        val isSelected = selectedTile?.x == tile.x && selectedTile.y == tile.y
                        val isMoveSource = moveSourceTile?.x == tile.x && moveSourceTile.y == tile.y
                        val isInSprinklerRange = sprinklerAffectedCoords.contains(tile.x to tile.y) && !isSelected

                        FarmTileCell(
                            tile = tile,
                            isSelected = isSelected,
                            isMoveSource = isMoveSource,
                            isInSprinklerRange = isInSprinklerRange,
                            seasonalBonusCrops = seasonalBonusCrops,
                            onClick = { onTileClick(tile) },
                            modifier = Modifier.size(60.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FarmTopBar(
    player: Player,
    season: Season,
    seasonTimerSec: Int,
    seasonalBonusCrops: Set<String>,
    silo: Silo,
    unclaimedQuestsCount: Int,
    onOpenQuests: () -> Unit,
    onOpenSilo: () -> Unit,
    onOpenPrestige: () -> Unit,
    onOpenBackup: () -> Unit
) {
    val mins = seasonTimerSec / 60
    val secs = seasonTimerSec % 60
    val timerStr = "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"

    Surface(
        color = Color(0xFF1B5E20),
        contentColor = Color.White,
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            // Row 1: Player Stats, Backup & Silo
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Coins & Level
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = Color(0xFFFFD54F),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = "🪙 ${player.coins}",
                            color = Color.Black,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Column {
                        Text(
                            text = "Level ${player.level}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "XP ${player.xp}/${player.xpForNextLevel}",
                            fontSize = 10.sp,
                            color = Color.LightGray
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Local Save Backup Button
                    Surface(
                        color = Color(0xFF0288D1),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.clickable(onClick = onOpenBackup)
                    ) {
                        Text(
                            text = "💾 Backup",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }

                    // Prestige Tier Badge
                    Surface(
                        color = Color(0xFFF57F17),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.clickable(onClick = onOpenPrestige)
                    ) {
                        Text(
                            text = "🏆 Tier ${player.tier}",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }

                    // Silo Button
                    Button(
                        onClick = onOpenSilo,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF388E3C)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        SiloBuildingIcon(level = 1, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "${silo.totalItems}/${silo.maxCapacity}", fontSize = 11.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Row 2: Season, Daily Quests & Seasonal Bonus Crops
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${season.icon} ${season.displayName}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "⏱️ $timerStr",
                        fontSize = 12.sp,
                        color = Color(0xFFFFF9C4)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Daily Quests Button
                    Surface(
                        color = if (unclaimedQuestsCount > 0) Color(0xFFFF8F00) else Color(0xFF388E3C),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.clickable(onClick = onOpenQuests)
                    ) {
                        Text(
                            text = if (unclaimedQuestsCount > 0) "📜 Quests ($unclaimedQuestsCount)" else "📜 Quests",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    // Active Seasonal Bonus Crops
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(text = "2x:", fontSize = 11.sp, color = Color.LightGray)
                        if (seasonalBonusCrops.isEmpty()) {
                            Text(text = "None", fontSize = 11.sp, color = Color.Gray)
                        } else {
                            seasonalBonusCrops.forEach { cropId ->
                                CropCatalog.getCropById(cropId)?.let { crop ->
                                    Text(text = crop.icon, fontSize = 15.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FarmTileCell(
    tile: FarmTile,
    isSelected: Boolean,
    isMoveSource: Boolean,
    isInSprinklerRange: Boolean,
    seasonalBonusCrops: Set<String>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = when {
        isMoveSource -> Color(0xFF0288D1)
        isSelected && tile.structure is TileStructure.Sprinkler -> Color(0xFF01579B)
        isInSprinklerRange -> Color(0xFF0288D1)
        isSelected -> Color(0xFFFF9800)
        (tile.structure as? TileStructure.CropPlot)?.isWatered == true -> Color(0xFF29B6F6)
        else -> Color(0xFFAED581)
    }
    val borderWidth = when {
        isMoveSource -> 3.dp
        isSelected && tile.structure is TileStructure.Sprinkler -> 3.dp
        isInSprinklerRange -> 2.5.dp
        isSelected -> 2.dp
        else -> 1.dp
    }

    val tileBg = when (tile.structure) {
        is TileStructure.CropPlot -> Color(0xFF795548) // Soil brown
        is TileStructure.AnimalPen -> Color(0xFF8D6E63) // Barn brown
        is TileStructure.Sprinkler -> Color(0xFFB2EBF2) // Water blue
        is TileStructure.SiloBuilding -> Color(0xFFFFECB3) // Silo gold
        is TileStructure.Empty -> Color(0xFFC8E6C9) // Grass
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(tileBg)
            .border(borderWidth, borderColor, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        when (val struct = tile.structure) {
            is TileStructure.CropPlot -> {
                if (struct.crop != null) {
                    val isReady = struct.isReadyForHarvest
                    val isBonus = seasonalBonusCrops.contains(struct.crop.id)

                    if (!isReady) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxSize().padding(3.dp)
                        ) {
                            CropGraphic(
                                cropId = struct.crop.id,
                                isReady = false,
                                growthRatio = struct.growthRatio,
                                modifier = Modifier.size(38.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            LinearProgressIndicator(
                                progress = { struct.growthRatio },
                                modifier = Modifier
                                    .fillMaxWidth(0.82f)
                                    .height(3.dp),
                                color = if (struct.isWatered) Color(0xFF0288D1) else Color(0xFF4CAF50)
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CropGraphic(
                                cropId = struct.crop.id,
                                isReady = true,
                                growthRatio = 1f,
                                modifier = Modifier.size(46.dp)
                            )
                            if (isBonus) {
                                Surface(
                                    color = Color(0xFFFF9800),
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(2.dp)
                                ) {
                                    Text(
                                        text = "2x",
                                        color = Color.White,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text(text = if (struct.isWatered) "💧" else "🟫", fontSize = 14.sp, color = Color.LightGray)
                }
            }
            is TileStructure.AnimalPen -> {
                if (struct.animal != null) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        val isReady = struct.produceProgressSec >= struct.animal.produceTimeSeconds
                        Text(text = struct.animal.icon, fontSize = 20.sp)

                        if (!isReady) {
                            val ratio = (struct.produceProgressSec / struct.animal.produceTimeSeconds).coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier
                                    .fillMaxWidth(0.8f)
                                    .height(3.dp),
                                color = Color(0xFFFFB300)
                            )
                        } else {
                            Surface(
                                color = Color(0xFFFF9800),
                                shape = CircleShape
                            ) {
                                Text(
                                    text = "✨",
                                    color = Color.White,
                                    fontSize = 8.sp,
                                    modifier = Modifier.padding(2.dp)
                                )
                            }
                        }
                    }
                } else {
                    Text(text = "🛖", fontSize = 14.sp)
                }
            }
            is TileStructure.Sprinkler -> {
                Text(text = "🚰", fontSize = 20.sp)
            }
            is TileStructure.SiloBuilding -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    SiloBuildingIcon(
                        level = struct.level,
                        modifier = Modifier.size(34.dp)
                    )
                    Surface(
                        color = Color(0xFF2E7D32),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "Lv${struct.level}",
                            color = Color.White,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                        )
                    }
                }
            }
            is TileStructure.Empty -> {
                Text(text = "+", fontSize = 14.sp, color = Color(0xFF558B2F), textAlign = TextAlign.Center)
            }
        }

        if (isInSprinklerRange) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color(0x5529B6F6))
            )
            Surface(
                color = Color(0xCC0288D1),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(2.dp)
            ) {
                Text(
                    text = "💧",
                    fontSize = 8.sp,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
            }
        }

        if (isMoveSource) {
            Surface(
                color = Color(0xFF0288D1),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
            ) {
                Text(
                    text = "↔️",
                    color = Color.White,
                    fontSize = 8.sp,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun FarmBottomActionBar(
    emptyCropPlotsCount: Int,
    emptyAnimalPensCount: Int,
    readyHarvestCount: Int,
    isMoveActive: Boolean,
    canExpand: Boolean,
    onPlantClick: () -> Unit,
    onAddAnimalClick: () -> Unit,
    onHarvestAllClick: () -> Unit,
    onBuildClick: () -> Unit,
    onMoveClick: () -> Unit,
    onExpandClick: () -> Unit
) {
    Surface(
        color = Color.White,
        shadowElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
    ) {
        Column(
            modifier = Modifier
                .padding(vertical = 8.dp, horizontal = 8.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Row 1: Crops, Animals, Harvest All
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onPlantClick,
                    modifier = Modifier.weight(1f).padding(horizontal = 2.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                ) {
                    Text("🌱 Crops ($emptyCropPlotsCount)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onAddAnimalClick,
                    modifier = Modifier.weight(1f).padding(horizontal = 2.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6D4C41))
                ) {
                    Text("🛖 Animals ($emptyAnimalPensCount)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onHarvestAllClick,
                    enabled = readyHarvestCount > 0,
                    modifier = Modifier.weight(1f).padding(horizontal = 2.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (readyHarvestCount > 0) Color(0xFFFF8F00) else Color.Gray
                    )
                ) {
                    Text(
                        text = if (readyHarvestCount > 0) "✨ Harvest ($readyHarvestCount)" else "✨ Harvest",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Row 2: Build Menu, Move Tiles, Expand Farm
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onBuildClick,
                    modifier = Modifier.weight(1f).padding(horizontal = 2.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF455A64))
                ) {
                    Text("🔨 Build", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onMoveClick,
                    modifier = Modifier.weight(1f).padding(horizontal = 2.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isMoveActive) Color(0xFF01579B) else Color(0xFF0288D1)
                    )
                ) {
                    Text(
                        text = if (isMoveActive) "↔️ Moving..." else "↔️ Move",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = onExpandClick,
                    enabled = canExpand,
                    modifier = Modifier.weight(1f).padding(horizontal = 2.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (canExpand) Color(0xFF1565C0) else Color.Gray
                    )
                ) {
                    Text(
                        text = if (canExpand) "🚜 Expand" else "🚜 Max Size",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
