package com.example.verdantacre.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.verdantacre.model.Crop
import com.example.verdantacre.model.CropCatalog
import com.example.verdantacre.model.Player

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CropPickerBottomSheet(
    player: Player,
    emptyPlotsCount: Int,
    seasonalBonusCrops: Set<String>,
    onDismiss: () -> Unit,
    onPlaceCropOnTile: (Crop) -> Unit,
    onPlantAllCrops: (Crop) -> Unit
) {
    var selectedTierFilter by remember { mutableStateOf<Int?>(null) }
    var selectedCrop by remember { mutableStateOf<Crop?>(null) }

    val filteredCrops = remember(selectedTierFilter) {
        if (selectedTierFilter == null) {
            CropCatalog.ALL_CROPS
        } else {
            CropCatalog.getCropsForTier(selectedTierFilter!!)
        }
    }

    val activeCrop = selectedCrop
        ?.takeIf { sel -> filteredCrops.any { it.id == sel.id } }
        ?: filteredCrops.firstOrNull { player.level >= it.unlockLevel }

    val canPlaceActiveCrop = activeCrop != null &&
        player.level >= activeCrop.unlockLevel &&
        player.canAfford(activeCrop.seedCost)

    val affordablePlantCount = if (activeCrop != null && activeCrop.seedCost > 0 && player.level >= activeCrop.unlockLevel) {
        minOf(emptyPlotsCount, (player.coins / activeCrop.seedCost).toInt())
    } else 0
    val plantAllCost = (activeCrop?.seedCost ?: 0L) * affordablePlantCount

    @Suppress("DEPRECATION")
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "🌱 Plant Crops",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                TextButton(
                    onClick = onDismiss,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("✕ Close", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Explicit action buttons for the currently selected crop
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        activeCrop?.let { crop -> onPlaceCropOnTile(crop) }
                    },
                    enabled = canPlaceActiveCrop,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (activeCrop != null) {
                            "🎯 Place ${activeCrop.name} (${activeCrop.seedCost} 🪙)"
                        } else {
                            "🎯 Place on Tile"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                Button(
                    onClick = {
                        activeCrop?.let { crop -> onPlantAllCrops(crop) }
                    },
                    enabled = affordablePlantCount > 0 && activeCrop != null,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B5E20)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (activeCrop != null && affordablePlantCount > 0) {
                            "🌱 Plant $affordablePlantCount ${activeCrop.name} ($plantAllCost 🪙)"
                        } else {
                            "🌱 Plant All ($emptyPlotsCount)"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Active Crop Bonuses Summary Banner
            Surface(
                color = Color(0xFFE8F5E9),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "✨ Active Crop Bonuses",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color(0xFF1B5E20)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "🏆 Tier ${player.tier} Bonus: +${(player.tier * 20)}% Sell Price • +${(player.tier * 15)}% Speed",
                        fontSize = 11.sp,
                        color = Color(0xFF2E7D32)
                    )
                }
            }

            // Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedTierFilter == null,
                    onClick = { selectedTierFilter = null },
                    label = { Text("All") }
                )
                FilterChip(
                    selected = selectedTierFilter == 0,
                    onClick = { selectedTierFilter = 0 },
                    label = { Text("Base") }
                )
                FilterChip(
                    selected = selectedTierFilter == 1,
                    onClick = { selectedTierFilter = 1 },
                    label = { Text("Tier 1") }
                )
                FilterChip(
                    selected = selectedTierFilter == 2,
                    onClick = { selectedTierFilter = 2 },
                    label = { Text("Tier 2") }
                )
                FilterChip(
                    selected = selectedTierFilter == 3,
                    onClick = { selectedTierFilter = 3 },
                    label = { Text("Tier 3") }
                )
            }

            // Crop Grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .padding(bottom = 16.dp)
            ) {
                items(filteredCrops, key = { it.id }) { crop ->
                    val isUnlocked = player.level >= crop.unlockLevel
                    val canAfford = player.canAfford(crop.seedCost)
                    val isSeasonalBonus = seasonalBonusCrops.contains(crop.id)
                    val isSelected = activeCrop?.id == crop.id

                    CropCard(
                        crop = crop,
                        player = player,
                        isUnlocked = isUnlocked,
                        canAfford = canAfford,
                        isSelected = isSelected,
                        isSeasonalBonus = isSeasonalBonus,
                        onSelect = {
                            if (isUnlocked) {
                                selectedCrop = crop
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CropCard(
    crop: Crop,
    player: Player,
    isUnlocked: Boolean,
    canAfford: Boolean,
    isSelected: Boolean,
    isSeasonalBonus: Boolean,
    onSelect: () -> Unit
) {
    val seasonalMultiplier = if (isSeasonalBonus) 2.0f else 1.0f
    val tierMultiplier = player.cropSellBonusMultiplier
    val totalSellPrice = (crop.baseSellPrice * seasonalMultiplier * tierMultiplier).toLong().coerceAtLeast(1L)
    val basePrice = crop.baseSellPrice.toLong()
    val bonusPrice = (totalSellPrice - basePrice).coerceAtLeast(0L)

    val effectiveGrowthSec = (crop.growthTimeSeconds / player.speedBonusMultiplier).toInt().coerceAtLeast(1)
    val isActionable = isUnlocked && canAfford

    val bgColor = if (!isActionable) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    } else if (isSeasonalBonus) {
        Color(0xFFFFF8E1)
    } else {
        MaterialTheme.colorScheme.surface
    }

    val borderColor = if (isSelected && isUnlocked) {
        Color(0xFF2E7D32)
    } else if (isSeasonalBonus && isActionable) {
        Color(0xFFFFB300)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(
                width = if (isSelected && isUnlocked) 3.dp else if (isSeasonalBonus && isActionable) 2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(enabled = isUnlocked, onClick = onSelect),
        colors = CardDefaults.cardColors(containerColor = bgColor)
    ) {
        Box(modifier = Modifier.padding(10.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(text = crop.icon, fontSize = 32.sp)

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = crop.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = if (isActionable) MaterialTheme.colorScheme.onSurface else Color.Gray
                )

                Text(
                    text = "Seed: ${crop.seedCost} 🪙 • Lvl ${crop.unlockLevel}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (canAfford) Color(0xFF1B5E20) else Color(0xFFC62828)
                )

                Spacer(modifier = Modifier.height(6.dp))

                if (isUnlocked) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (player.speedBonusMultiplier > 1.0f) "⚡ ${effectiveGrowthSec}s" else "⏱️ ${crop.growthTimeSeconds}s",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )

                        Text(
                            text = "Sells: $totalSellPrice 🪙",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (bonusPrice > 0) Color(0xFFE65100) else Color(0xFF2E7D32)
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Base: $basePrice 🪙",
                            fontSize = 10.sp,
                            color = Color.Gray
                        )
                        if (bonusPrice > 0) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "(+$bonusPrice 🪙 bonus)",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFE65100)
                            )
                        }
                    }
                } else {
                    Badge(
                        containerColor = Color.DarkGray,
                        contentColor = Color.White
                    ) {
                        Text(text = "🔒 Unlocks Lvl ${crop.unlockLevel}", fontSize = 10.sp)
                    }
                }
            }

            if (isSeasonalBonus && isUnlocked) {
                Surface(
                    color = Color(0xFFFF9800),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        text = "2x BONUS!",
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
