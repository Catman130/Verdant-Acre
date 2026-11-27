package com.example.verdantacre.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.verdantacre.model.AnimalCatalog
import com.example.verdantacre.model.CropCatalog
import com.example.verdantacre.model.FarmTile
import com.example.verdantacre.model.Silo
import com.example.verdantacre.model.SiloConfig
import com.example.verdantacre.model.TileStructure

@Composable
fun SiloDialog(
    silo: Silo,
    siloTiles: List<FarmTile>,
    playerCoins: Long,
    seasonalBonusCrops: Set<String>,
    onDismiss: () -> Unit,
    onSellItem: (itemId: String, quantity: Int) -> Unit,
    onSellAll: () -> Unit,
    onUpgradeSiloAt: (x: Int, y: Int) -> Unit
) {
    val items = silo.storage.entries.toList()
    val capacityProgress = if (silo.maxCapacity > 0) {
        (silo.totalItems.toFloat() / silo.maxCapacity).coerceIn(0f, 1f)
    } else 0f

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SiloBuildingIcon(level = 1, modifier = Modifier.size(28.dp))
                Text(text = "Farm Silo Storage", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Capacity Progress
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Placed Silos: ${siloTiles.size}",
                        fontSize = 13.sp,
                        color = Color.Gray
                    )
                    Text(
                        text = "${silo.totalItems} / ${silo.maxCapacity}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                LinearProgressIndicator(
                    progress = { capacityProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    color = if (silo.maxCapacity == 0 || silo.remainingCapacity == 0) Color.Red else Color(0xFF2E7D32)
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Placed Silo Buildings & Per-Silo Upgrades (Levels 1..3)
                if (siloTiles.isEmpty()) {
                    Surface(
                        color = Color(0xFFFFF3E0),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No Silo placed yet! Open the Build Menu to place a Silo (${SiloConfig.BASE_BUILD_COST} 🪙) on your farm.",
                            fontSize = 12.sp,
                            color = Color(0xFFE65100),
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                } else {
                    Surface(
                        color = Color(0xFFF1F8E9),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "🏗️ Silo Buildings (Max Lv ${SiloConfig.MAX_LEVEL})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1B5E20)
                            )
                            siloTiles.forEachIndexed { idx, tile ->
                                val struct = tile.structure as? TileStructure.SiloBuilding ?: return@forEachIndexed
                                val upgradeCost = struct.upgradeCost
                                val canAffordUpgrade = upgradeCost != null && playerCoins >= upgradeCost

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SiloBuildingIcon(
                                        level = struct.level,
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Silo #${idx + 1} (${tile.x + 1},${tile.y + 1}) • Lv ${struct.level}/${SiloConfig.MAX_LEVEL}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Capacity: +${struct.capacity}",
                                            fontSize = 10.sp,
                                            color = Color.Gray
                                        )
                                    }

                                    if (struct.isMaxLevel || upgradeCost == null) {
                                        Surface(
                                            color = Color(0xFF2E7D32),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = "✅ Max Lv",
                                                color = Color.White,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    } else {
                                        Button(
                                            onClick = { onUpgradeSiloAt(tile.x, tile.y) },
                                            enabled = canAffordUpgrade,
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                            modifier = Modifier.height(30.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                                        ) {
                                            Text(
                                                text = "Lv ${struct.level + 1} ($upgradeCost 🪙)",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (items.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "Silo is empty. Harvest crops & animal goods!", color = Color.Gray, fontSize = 12.sp)
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                    ) {
                        items(items, key = { it.key }) { (itemId, qty) ->
                            SiloItemRow(
                                itemId = itemId,
                                qty = qty,
                                seasonalBonusCrops = seasonalBonusCrops,
                                onSellItem = onSellItem
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (items.isNotEmpty()) {
                Button(
                    onClick = onSellAll,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE65100))
                ) {
                    Text(text = "Sell All")
                }
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(text = "Close")
            }
        }
    )
}

@Composable
private fun SiloItemRow(
    itemId: String,
    qty: Int,
    seasonalBonusCrops: Set<String>,
    onSellItem: (itemId: String, quantity: Int) -> Unit
) {
    val crop = CropCatalog.getCropById(itemId)
    val animal = AnimalCatalog.getAnimalById(itemId)

    val icon = crop?.icon ?: animal?.icon ?: "📦"
    val name = crop?.name ?: animal?.productName ?: itemId
    val basePrice = crop?.baseSellPrice ?: animal?.baseSellPrice ?: 10
    val isSeasonalBonus = crop != null && seasonalBonusCrops.contains(crop.id)
    val unitPrice = if (isSeasonalBonus) basePrice * 2 else basePrice

    var selectedQty by remember(itemId, qty) { mutableStateOf(qty) }
    val safeQty = selectedQty.coerceIn(1, qty)
    val totalSellPrice = unitPrice.toLong() * safeQty

    Surface(
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
    ) {
        Column(
            modifier = Modifier
                .padding(10.dp)
                .fillMaxWidth()
        ) {
            // Header: Icon, Name, Unit price & stock
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = icon, fontSize = 24.sp)
                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        if (isSeasonalBonus) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Surface(
                                color = Color(0xFFFF9800),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "2x",
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Text(text = "Stock: $qty • $unitPrice 🪙 ea", fontSize = 11.sp, color = Color.Gray)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Presets & Minus/Plus Quantity Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Preset Chips: 1, 5, 10, Max
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(1, 5, 10).forEach { preset ->
                        if (qty >= preset) {
                            SuggestionChip(
                                onClick = { selectedQty = preset },
                                label = { Text("$preset", fontSize = 10.sp) },
                                modifier = Modifier.height(26.dp)
                            )
                        }
                    }
                    SuggestionChip(
                        onClick = { selectedQty = qty },
                        label = { Text("Max", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                        modifier = Modifier.height(26.dp)
                    )
                }

                // Minus & Plus stepper
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedIconButton(
                        onClick = { if (safeQty > 1) selectedQty = safeQty - 1 },
                        enabled = safeQty > 1,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Text("-", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }

                    Text(
                        text = "$safeQty",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )

                    OutlinedIconButton(
                        onClick = { if (safeQty < qty) selectedQty = safeQty + 1 },
                        enabled = safeQty < qty,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Text("+", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Sell Button
            Button(
                onClick = { onSellItem(itemId, safeQty) },
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 4.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
            ) {
                Text(text = "Sell $safeQty ($totalSellPrice 🪙)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
