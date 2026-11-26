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
    onDismiss: () -> Unit,
    onAnimalSelected: (Animal) -> Unit
) {
    var selectedTierFilter by remember { mutableStateOf<Int?>(null) }

    val filteredAnimals = remember(selectedTierFilter) {
        if (selectedTierFilter == null) {
            AnimalCatalog.ALL_ANIMALS
        } else {
            AnimalCatalog.getAnimalsForTier(selectedTierFilter!!)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = "🛖 Select Animal for Pen",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 12.dp)
            )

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
                    .heightIn(max = 420.dp)
                    .padding(bottom = 16.dp)
            ) {
                items(filteredAnimals, key = { it.id }) { animal ->
                    val isUnlocked = playerLevel >= animal.unlockLevel

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable(enabled = isUnlocked) { onAnimalSelected(animal) },
                        colors = CardDefaults.cardColors(
                            containerColor = if (isUnlocked) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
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
                                    color = if (isUnlocked) MaterialTheme.colorScheme.onSurface else Color.Gray
                                )

                                Text(
                                    text = "Produces: ${animal.productName}",
                                    fontSize = 11.sp,
                                    color = Color.Gray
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
                                            text = "${animal.baseSellPrice}🪙",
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
