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
import com.example.verdantacre.model.Animal
import com.example.verdantacre.model.AnimalCatalog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnimalPickerBottomSheet(
    playerLevel: Int,
    playerCoins: Long,
    emptyPensCount: Int,
    onDismiss: () -> Unit,
    onPlaceAnimalOnTile: (Animal) -> Unit,
    onAddAllAnimals: (Animal) -> Unit
) {
    var selectedTierFilter by remember { mutableStateOf<Int?>(null) }
    var selectedAnimal by remember { mutableStateOf<Animal?>(null) }

    val filteredAnimals = remember(selectedTierFilter) {
        if (selectedTierFilter == null) {
            AnimalCatalog.ALL_ANIMALS
        } else {
            AnimalCatalog.getAnimalsForTier(selectedTierFilter!!)
        }
    }

    val activeAnimal = selectedAnimal
        ?.takeIf { sel -> filteredAnimals.any { it.id == sel.id } }
        ?: filteredAnimals.firstOrNull { playerLevel >= it.unlockLevel }

    val canPlaceActiveAnimal = activeAnimal != null &&
        playerLevel >= activeAnimal.unlockLevel &&
        playerCoins >= activeAnimal.buyCost

    val affordableAddCount = if (activeAnimal != null && activeAnimal.buyCost > 0 && playerLevel >= activeAnimal.unlockLevel) {
        minOf(emptyPensCount, (playerCoins / activeAnimal.buyCost).toInt())
    } else 0
    val addAllCost = (activeAnimal?.buyCost ?: 0L) * affordableAddCount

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
                    text = "🛖 Buy Animals",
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

            // Explicit action buttons for the currently selected animal
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        activeAnimal?.let { animal -> onPlaceAnimalOnTile(animal) }
                    },
                    enabled = canPlaceActiveAnimal,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (activeAnimal != null) {
                            "🎯 Place ${activeAnimal.name} (${activeAnimal.buyCost} 🪙)"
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
                        activeAnimal?.let { animal -> onAddAllAnimals(animal) }
                    },
                    enabled = affordableAddCount > 0 && activeAnimal != null,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6D4C41)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (activeAnimal != null && affordableAddCount > 0) {
                            "🛖 Buy $affordableAddCount ${activeAnimal.name} ($addAllCost 🪙)"
                        } else {
                            "🛖 Buy All ($emptyPensCount)"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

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

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .padding(bottom = 16.dp)
            ) {
                items(filteredAnimals, key = { it.id }) { animal ->
                    val isUnlocked = playerLevel >= animal.unlockLevel
                    val canAfford = playerCoins >= animal.buyCost
                    val isActionable = isUnlocked && canAfford
                    val isSelected = activeAnimal?.id == animal.id

                    val borderColor = if (isSelected && isUnlocked) {
                        Color(0xFF6D4C41)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                width = if (isSelected && isUnlocked) 3.dp else 1.dp,
                                color = borderColor,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable(enabled = isUnlocked) {
                                selectedAnimal = animal
                            },
                        colors = CardDefaults.cardColors(
                            containerColor = if (isActionable) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Box(modifier = Modifier.padding(10.dp)) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                Text(text = animal.icon, fontSize = 32.sp)

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = animal.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = if (isActionable) MaterialTheme.colorScheme.onSurface else Color.Gray
                                )

                                Text(
                                    text = "Buy: ${animal.buyCost} 🪙 • ${animal.productName}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (canAfford) Color(0xFF6D4C41) else Color(0xFFC62828)
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                if (isUnlocked) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "⏱️ ${animal.produceTimeSeconds}s",
                                            fontSize = 12.sp
                                        )

                                        Text(
                                            text = "Sells: ${animal.baseSellPrice}🪙",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF2E7D32)
                                        )
                                    }
                                } else {
                                    Badge(
                                        containerColor = Color.DarkGray,
                                        contentColor = Color.White
                                    ) {
                                        Text(text = "🔒 Unlocks Lvl ${animal.unlockLevel}", fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
