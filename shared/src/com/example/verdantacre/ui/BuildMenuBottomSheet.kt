package com.example.verdantacre.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.verdantacre.game.BuildingType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuildMenuBottomSheet(
    playerCoins: Long,
    farmExpansionCost: Long,
    canExpandFarm: Boolean,
    onDismiss: () -> Unit,
    onBuildSelected: (BuildingType) -> Unit,
) {
    val options = BuildingType.entries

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
            Text(
                text = "🔨 Farm Build Menu",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                items(options) { item ->
                    val effectiveCost = if (item == BuildingType.FARM_EXPANSION) farmExpansionCost else item.cost
                    val isEnabled = when (item) {
                        BuildingType.FARM_EXPANSION -> canExpandFarm
                        BuildingType.DEMOLISH -> true
                        else -> playerCoins >= effectiveCost
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable(enabled = isEnabled) { onBuildSelected(item) },
                        colors = CardDefaults.cardColors(
                            containerColor = if (isEnabled) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(12.dp)
                                .fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (item == BuildingType.SILO) {
                                SiloBuildingIcon(
                                    level = 1,
                                    modifier = Modifier.size(38.dp)
                                )
                            } else {
                                Text(text = item.icon, fontSize = 32.sp)
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.displayName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                                Text(
                                    text = item.description,
                                    fontSize = 12.sp,
                                    color = Color.Gray
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            val buttonColor = when {
                                item == BuildingType.DEMOLISH -> Color(0xFFC62828)
                                (item == BuildingType.FARM_EXPANSION && canExpandFarm) -> Color(0xFF1565C0)
                                isEnabled -> Color(0xFF2E7D32)
                                else -> Color.Gray
                            }

                            val buttonLabel = when (item) {
                                BuildingType.DEMOLISH -> "Demolish (50%)"
                                BuildingType.FARM_EXPANSION -> if (canExpandFarm) "$effectiveCost 🪙" else "Max Size"
                                else -> "$effectiveCost 🪙"
                            }

                            Button(
                                onClick = { onBuildSelected(item) },
                                enabled = isEnabled,
                                colors = ButtonDefaults.buttonColors(containerColor = buttonColor)
                            ) {
                                Text(
                                    text = buttonLabel,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
