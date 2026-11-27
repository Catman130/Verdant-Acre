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
import androidx.compose.ui.window.Dialog
import com.example.verdantacre.model.FarmGrid
import com.example.verdantacre.model.Player
import com.example.verdantacre.model.PrestigeRequirements

@Composable
fun PrestigeDialog(
    player: Player,
    farmGrid: FarmGrid,
    onDismiss: () -> Unit,
    onLevelUpTier: () -> Unit,
) {
    val reqs = PrestigeRequirements.forTier(player.tier)
    val isMet = reqs.isMet(player, farmGrid.expansionLevel)

    val goldRatio = (player.coins.toFloat() / reqs.requiredGold.toFloat()).coerceIn(0f, 1f)
    val cropsRatio = (player.currentTierCropsSold.toFloat() / reqs.requiredCropsSold.toFloat()).coerceIn(0f, 1f)
    val farmRatio = (farmGrid.expansionLevel.toFloat() / reqs.requiredExpansionLevel.toFloat()).coerceIn(0f, 1f)
    val levelRatio = (player.level.toFloat() / reqs.requiredPlayerLevel.toFloat()).coerceIn(0f, 1f)

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFDE7))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Title & Current Tier
                Text(
                    text = "🏆 Prestige Tier ${player.tier}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = Color(0xFFF57F17)
                )

                Text(
                    text = "Player Level Cap: ${player.maxLevelForTier}",
                    fontSize = 12.sp,
                    color = Color.Gray,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // Current Tier Bonuses Card
                Surface(
                    color = Color(0xFFFFF59D),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Text(
                            text = "✨ Active Tier Bonuses:",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color(0xFFF57F17)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "• Crop Sell Bonus: +${(player.tier * 20)}% value",
                            fontSize = 12.sp,
                            color = Color(0xFF333333)
                        )
                        Text(
                            text = "• Speed Bonus: +${(player.tier * 15)}% growth & produce speed",
                            fontSize = 12.sp,
                            color = Color(0xFF333333)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Section Title
                Text(
                    text = "Requirements for Tier ${player.tier + 1}:",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color(0xFF37474F),
                    modifier = Modifier
                        .align(Alignment.Start)
                        .padding(bottom = 8.dp)
                )

                // Requirement 1: Player Level
                RequirementRow(
                    label = "⭐ Player Level",
                    current = player.level.toString(),
                    required = reqs.requiredPlayerLevel.toString(),
                    progress = levelRatio,
                    isFulfilled = player.level >= reqs.requiredPlayerLevel
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Requirement 2: Gold
                RequirementRow(
                    label = "🪙 Gold (Coins)",
                    current = player.coins.toString(),
                    required = reqs.requiredGold.toString(),
                    progress = goldRatio,
                    isFulfilled = player.coins >= reqs.requiredGold
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Requirement 3: Current-Tier Crops Sold
                RequirementRow(
                    label = "🌾 Tier ${reqs.requiredCropTier} Crops Sold",
                    current = player.currentTierCropsSold.toString(),
                    required = reqs.requiredCropsSold.toString(),
                    progress = cropsRatio,
                    isFulfilled = player.currentTierCropsSold >= reqs.requiredCropsSold
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Requirement 4: Farm Size
                RequirementRow(
                    label = "🚜 Farm Size",
                    current = "${farmGrid.size}×${farmGrid.size}",
                    required = "${reqs.requiredFarmSize}×${reqs.requiredFarmSize}",
                    progress = farmRatio,
                    isFulfilled = farmGrid.expansionLevel >= reqs.requiredExpansionLevel
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OutlinedButton(onClick = onDismiss) {
                        Text("Close")
                    }

                    Button(
                        onClick = onLevelUpTier,
                        enabled = isMet,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF57F17))
                    ) {
                        Text("Level Up Tier 🏆", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun RequirementRow(
    label: String,
    current: String,
    required: String,
    progress: Float,
    isFulfilled: Boolean
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (isFulfilled) "✅ " else "❌ ",
                    fontSize = 12.sp
                )
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF37474F)
                )
            }
            Text(
                text = "$current / $required",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (isFulfilled) Color(0xFF2E7D32) else Color(0xFFC62828)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp),
            color = if (isFulfilled) Color(0xFF4CAF50) else Color(0xFFFFB300),
            trackColor = Color(0xFFE0E0E0)
        )
    }
}
