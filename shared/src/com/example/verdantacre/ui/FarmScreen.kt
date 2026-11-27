package com.example.verdantacre.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.verdantacre.game.BuildingType
import com.example.verdantacre.game.GameViewModel
import com.example.verdantacre.model.*

@Composable
fun FarmScreen(viewModel: GameViewModel) {
    val state by viewModel.uiState.collectAsState()
    var isAnimalPickerOpen by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            FarmTopBar(
                player = state.player,
                season = state.season,
                seasonTimerSec = state.seasonTimerSeconds,
                seasonalBonusCrops = state.seasonalBonusCrops,
                silo = state.silo,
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
                onPlantClick = { viewModel.openPlantPicker() },
                onAddAnimalClick = { isAnimalPickerOpen = true },
                onHarvestAllClick = { viewModel.harvestAllReady() },
                onBuildClick = { viewModel.openBuildMenu() },
                onExpandClick = { viewModel.expandFarmSquare() }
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
                // Active Placement Mode Banner
                state.activePlacement?.let { placement ->
                    Surface(
                        color = Color(0xFFFF6D00),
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
                                is PlacementSelection.PlantCrop -> "🎯 Target: Plant ${placement.crop.name} - Tap an empty plot!"
                                is PlacementSelection.AddAnimal -> "🎯 Target: Add ${placement.animal.name} - Tap an empty pen!"
                                is PlacementSelection.Build -> "🎯 Target: Build ${placement.buildingType.displayName} - Tap a tile!"
                                is PlacementSelection.Demolish -> "🎯 Target: Demolish - Tap a tile for 50% refund!"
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

                // Farm Squares Grid
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    items(state.farmSquares, key = { it.direction.index }) { farmSquare ->
                        FarmSquareCard(
                            farmSquare = farmSquare,
                            selectedTile = state.selectedTile,
                            seasonalBonusCrops = state.seasonalBonusCrops,
                            onTileClick = { tile -> viewModel.onTileClick(tile) }
                        )
                    }
                }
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
            onCropSelected = { crop -> viewModel.enterPlacementMode(PlacementSelection.PlantCrop(crop)) },
            onPlantAllCrops = { crop -> viewModel.plantAllCrops(crop) }
        )
    }

    if (isAnimalPickerOpen) {
        AnimalPickerBottomSheet(
            playerLevel = state.player.level,
            emptyPensCount = viewModel.getEmptyAnimalPensCount(),
            onDismiss = { isAnimalPickerOpen = false },
            onAnimalSelected = { animal ->
                viewModel.enterPlacementMode(PlacementSelection.AddAnimal(animal))
                isAnimalPickerOpen = false
            },
            onAddAllAnimals = { animal -> viewModel.assignAllAnimals(animal) }
        )
    }

    if (state.isBuildMenuOpen) {
        BuildMenuBottomSheet(
            playerCoins = state.player.coins,
            onDismiss = { viewModel.closeBuildMenu() },
            onBuildSelected = { buildingType ->
                if (buildingType == BuildingType.DEMOLISH) {
                    viewModel.enterPlacementMode(PlacementSelection.Demolish)
                } else if (buildingType == BuildingType.FARM_EXPANSION) {
                    viewModel.expandFarmSquare()
                } else if (buildingType == BuildingType.SILO) {
                    viewModel.upgradeSilo()
                } else {
                    viewModel.enterPlacementMode(PlacementSelection.Build(buildingType))
                }
            }
        )
    }

    if (state.isSiloDialogOpen) {
        SiloDialog(
            silo = state.silo,
            seasonalBonusCrops = state.seasonalBonusCrops,
            onDismiss = { viewModel.closeSiloDialog() },
            onSellItem = { itemId, qty -> viewModel.sellSiloItem(itemId, qty) },
            onSellAll = { viewModel.sellAllSilo() },
            onUpgradeSilo = { viewModel.upgradeSilo() }
        )
    }

    if (state.isPrestigeDialogOpen) {
        PrestigeDialog(
            player = state.player,
            farmSquareCount = state.farmSquares.size,
            onDismiss = { viewModel.closePrestigeDialog() },
            onLevelUpTier = { viewModel.performTierLevelUp() }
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
            text = { Text("Are you sure you want to reset your local farm? All local progress will be reset to default start!") },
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
private fun FarmTopBar(
    player: Player,
    season: Season,
    seasonTimerSec: Int,
    seasonalBonusCrops: Set<String>,
    silo: Silo,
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
                        Text(text = "🌾 ${silo.totalItems}/${silo.maxCapacity}", fontSize = 11.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Row 2: Season & Seasonal Bonus Crops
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

                // Active Seasonal Bonus Crops
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(text = "2x Bonus Crops: ", fontSize = 11.sp, color = Color.LightGray)
                    if (seasonalBonusCrops.isEmpty()) {
                        Text(text = "None", fontSize = 11.sp, color = Color.Gray)
                    } else {
                        seasonalBonusCrops.forEach { cropId ->
                            CropCatalog.getCropById(cropId)?.let { crop ->
                                Text(text = crop.icon, fontSize = 16.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FarmSquareCard(
    farmSquare: FarmSquare,
    selectedTile: FarmTile?,
    seasonalBonusCrops: Set<String>,
    onTileClick: (FarmTile) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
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
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "📍 ${farmSquare.direction.label} (5x5 Grid)",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = Color(0xFF1B5E20),
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // Render 5x5 Grid
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                farmSquare.tiles.forEach { row ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        row.forEach { tile ->
                            val isSelected = selectedTile?.squareIndex == tile.squareIndex &&
                                    selectedTile.x == tile.x && selectedTile.y == tile.y

                            FarmTileCell(
                                tile = tile,
                                isSelected = isSelected,
                                seasonalBonusCrops = seasonalBonusCrops,
                                onClick = { onTileClick(tile) },
                                modifier = Modifier.weight(1f)
                            )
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
    seasonalBonusCrops: Set<String>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (isSelected) Color(0xFFFF9800) else Color(0xFFAED581)
    val borderWidth = if (isSelected) 2.dp else 1.dp

    val tileBg = when (tile.structure) {
        is TileStructure.CropPlot -> Color(0xFF795548) // Soil brown
        is TileStructure.AnimalPen -> Color(0xFF8D6E63) // Barn brown
        is TileStructure.Sprinkler -> Color(0xFFB2EBF2) // Water blue
        is TileStructure.SiloBuilding -> Color(0xFFFFECB3) // Silo gold
        is TileStructure.Empty -> Color(0xFFC8E6C9) // Grass
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(6.dp))
            .background(tileBg)
            .border(borderWidth, borderColor, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        when (val struct = tile.structure) {
            is TileStructure.CropPlot -> {
                if (struct.crop != null) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        val isReady = struct.isReadyForHarvest
                        val isBonus = seasonalBonusCrops.contains(struct.crop.id)

                        Text(
                            text = if (isReady) struct.crop.icon else "🌱",
                            fontSize = 20.sp
                        )

                        if (!isReady) {
                            val ratio = (struct.growthProgressSec / struct.crop.growthTimeSeconds).coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier
                                    .fillMaxWidth(0.8f)
                                    .height(3.dp),
                                color = if (struct.isWatered) Color(0xFF0288D1) else Color(0xFF4CAF50)
                            )
                        } else {
                            Surface(
                                color = Color(0xFFFF9800),
                                shape = CircleShape
                            ) {
                                Text(
                                    text = if (isBonus) "2x!" else "✨",
                                    color = Color.White,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(2.dp)
                                )
                            }
                        }
                    }
                } else {
                    Text(text = "🟫", fontSize = 14.sp, color = Color.LightGray)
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
                Text(text = "🌾", fontSize = 20.sp)
            }
            is TileStructure.Empty -> {
                Text(text = "+", fontSize = 14.sp, color = Color(0xFF558B2F), textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun FarmBottomActionBar(
    emptyCropPlotsCount: Int,
    emptyAnimalPensCount: Int,
    readyHarvestCount: Int,
    onPlantClick: () -> Unit,
    onAddAnimalClick: () -> Unit,
    onHarvestAllClick: () -> Unit,
    onBuildClick: () -> Unit,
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
                // 1. Crops Button
                Button(
                    onClick = onPlantClick,
                    modifier = Modifier.weight(1f).padding(horizontal = 2.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                ) {
                    Text("🌱 Crops ($emptyCropPlotsCount)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                // 2. Animals Button
                Button(
                    onClick = onAddAnimalClick,
                    modifier = Modifier.weight(1f).padding(horizontal = 2.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6D4C41))
                ) {
                    Text("🛖 Animals ($emptyAnimalPensCount)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                // 3. Harvest All Button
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

            // Row 2: Build Menu & Expand Farm
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 4. Build Menu Button
                Button(
                    onClick = onBuildClick,
                    modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF455A64))
                ) {
                    Text("🔨 Build Menu", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                // 5. Expand Farm Button
                Button(
                    onClick = onExpandClick,
                    modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0))
                ) {
                    Text("🚜 Expand Farm", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
