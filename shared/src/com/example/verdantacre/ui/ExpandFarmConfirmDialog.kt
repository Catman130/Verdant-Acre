package com.example.verdantacre.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.verdantacre.model.FarmGrid

@Composable
fun ExpandFarmConfirmDialog(
    farmGrid: FarmGrid,
    playerCoins: Long,
    onDismiss: () -> Unit,
    onConfirmExpand: () -> Unit
) {
    val cost = farmGrid.nextExpansionCost
    val canAfford = playerCoins >= cost
    val newSize = farmGrid.nextSize
    val newTilesAdded = (newSize * newSize) - farmGrid.totalTiles

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "🚜 Expand Farm?",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1565C0)
                )
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Expand your farm by +1 tile in every direction (North, South, East, and West)?",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    color = Color(0xFFE3F2FD),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "• Current Size: ${farmGrid.size}×${farmGrid.size} (${farmGrid.totalTiles} tiles)",
                            fontSize = 12.sp,
                            color = Color(0xFF37474F)
                        )
                        Text(
                            text = "• New Size: ${newSize}×${newSize} (${newSize * newSize} tiles, +$newTilesAdded new tiles)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1565C0)
                        )
                        Text(
                            text = "• Upgrade Cost: $cost 🪙",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (canAfford) Color(0xFF2E7D32) else Color(0xFFC62828)
                        )
                        Text(
                            text = "• Your Coins: $playerCoins 🪙",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                }

                if (!canAfford) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Not enough coins! You need ${cost - playerCoins} more 🪙.",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFC62828)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmExpand,
                enabled = canAfford && farmGrid.canExpand,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0))
            ) {
                Text(text = "Expand ($cost 🪙)", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(text = "Cancel")
            }
        }
    )
}
