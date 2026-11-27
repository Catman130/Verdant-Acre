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
import com.example.verdantacre.model.FarmGridConfig
import com.example.verdantacre.model.FarmTile
import com.example.verdantacre.model.TileStructure

@Composable
fun DemolishConfirmDialog(
    targetTile: FarmTile,
    onDismiss: () -> Unit,
    onConfirmDemolish: () -> Unit
) {
    val structure = targetTile.structure
    val refundAmount = FarmGridConfig.getDemolishRefund(structure)
    val baseCost = FarmGridConfig.getBuildingCost(structure)

    val name = when (structure) {
        is TileStructure.CropPlot -> if (structure.crop != null) "Crop Plot (${structure.crop.name})" else "Crop Plot"
        is TileStructure.AnimalPen -> if (structure.animal != null) "Animal Pen (${structure.animal.name})" else "Animal Pen"
        is TileStructure.Sprinkler -> "Sprinkler"
        is TileStructure.SiloBuilding -> "Silo Building (Lv ${structure.level})"
        is TileStructure.Empty -> "Empty Plot"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = "🧹 Demolish Structure?", fontWeight = FontWeight.Bold, color = Color(0xFFC62828))
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Are you sure you want to demolish $name?",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    color = Color(0xFFFFEBEE),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(text = "• Original Cost: $baseCost 🪙", fontSize = 12.sp, color = Color.Gray)
                        Text(
                            text = "• 50% Refund: +$refundAmount 🪙",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2E7D32)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "This will permanently remove the building and any planted crop or animal on it.",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmDemolish,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828))
            ) {
                Text(text = "Demolish (+$refundAmount 🪙)", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(text = "Cancel")
            }
        }
    )
}
