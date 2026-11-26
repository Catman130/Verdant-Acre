package com.example.verdantacre.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.verdantacre.model.AnimalCatalog
import com.example.verdantacre.model.CropCatalog
import com.example.verdantacre.model.Silo

@Composable
fun SiloDialog(
    silo: Silo,
    seasonalBonusCrops: Set<String>,
    onDismiss: () -> Unit,
    onSellItem: (String) -> Unit,
    onSellAll: () -> Unit,
    onUpgradeSilo: () -> Unit
) {
    val items = silo.storage.entries.toList()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = "🌾 Farm Silo Storage", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Capacity Progress
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Capacity Level ${silo.level}", fontSize = 13.sp, color = Color.Gray)
                    Text(text = "${silo.totalItems} / ${silo.maxCapacity}", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(4.dp))

                LinearProgressIndicator(
                    progress = { (silo.totalItems.toFloat() / silo.maxCapacity).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    color = if (silo.remainingCapacity == 0) Color.Red else Color(0xFF2E7D32)
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (items.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "Silo is empty. Harvest crops & animal goods!", color = Color.Gray)
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                    ) {
                        items(items) { (itemId, qty) ->
                            val crop = CropCatalog.getCropById(itemId)
                            val animal = AnimalCatalog.getAnimalById(itemId)

                            val icon = crop?.icon ?: animal?.icon ?: "📦"
                            val name = crop?.name ?: animal?.productName ?: itemId
                            val basePrice = crop?.baseSellPrice ?: animal?.baseSellPrice ?: 10
                            val isSeasonalBonus = crop != null && seasonalBonusCrops.contains(crop.id)
                            val unitPrice = if (isSeasonalBonus) basePrice * 2 else basePrice
                            val totalPrice = unitPrice.toLong() * qty

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .padding(10.dp)
                                        .fillMaxWidth(),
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
                                        Text(text = "Qty: $qty • $unitPrice 🪙 ea", fontSize = 12.sp, color = Color.Gray)
                                    }

                                    Button(
                                        onClick = { onSellItem(itemId) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                                    ) {
                                        Text(text = "Sell ($totalPrice 🪙)", fontSize = 11.sp)
                                    }
                                }
                            }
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
            OutlinedButton(onClick = onUpgradeSilo) {
                Text(text = "Upgrade Silo (${silo.upgradeCost} 🪙)")
            }
        }
    )
}
