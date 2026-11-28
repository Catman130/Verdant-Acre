package com.example.verdantacre.ui

import androidx.compose.foundation.border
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
import com.example.verdantacre.model.DailyQuest
import com.example.verdantacre.model.DailyQuestBoard

@Composable
fun DailyQuestsDialog(
    questBoard: DailyQuestBoard,
    onDismiss: () -> Unit,
    onClaimQuest: (String) -> Unit,
    onClaimAll: () -> Unit
) {
    val claimableCount = questBoard.unclaimedCompletedCount
    val claimableTotalGold = questBoard.quests.filter { it.canClaim }.sumOf { it.rewardCoins }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFDF7)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "📜 Daily Quests",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1B5E20)
                        )
                        Text(
                            text = "3 fresh quests every day • ${questBoard.dateKey}",
                            fontSize = 11.sp,
                            color = Color(0xFF5D6B5E)
                        )
                    }

                    TextButton(
                        onClick = onDismiss,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("✕ Close", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Quest list
                questBoard.quests.forEach { quest ->
                    DailyQuestCard(
                        quest = quest,
                        onClaim = { onClaimQuest(quest.id) }
                    )
                }

                if (questBoard.allClaimed) {
                    Surface(
                        color = Color(0xFFE8F5E9),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "🎉 All daily quests completed! Check back tomorrow for 3 new quests.",
                            color = Color(0xFF1B5E20),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // Bottom actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (claimableCount > 1) {
                        Button(
                            onClick = onClaimAll,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE65100)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "🪙 Claim All (+$claimableTotalGold 🪙)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                    }

                    OutlinedButton(onClick = onDismiss) {
                        Text("Done", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyQuestCard(
    quest: DailyQuest,
    onClaim: () -> Unit
) {
    val bgColor = when {
        quest.isClaimed -> Color(0xFFF1F8E9)
        quest.canClaim -> Color(0xFFFFF8E1)
        else -> Color.White
    }
    val borderColor = when {
        quest.isClaimed -> Color(0xFFA5D6A7)
        quest.canClaim -> Color(0xFFFFB300)
        else -> Color(0xFFE0E0E0)
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (quest.canClaim) 2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(12.dp)
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(text = quest.icon, fontSize = 22.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = quest.title,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (quest.isClaimed) Color(0xFF4E6E50) else Color(0xFF1F2933)
                        )
                        Text(
                            text = "Reward: +${quest.rewardCoins} 🪙",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFE65100)
                        )
                    }
                }

                when {
                    quest.isClaimed -> {
                        Surface(
                            color = Color(0xFF2E7D32),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "✓ Claimed",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    quest.canClaim -> {
                        Button(
                            onClick = onClaim,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF57C00)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Claim +${quest.rewardCoins} 🪙",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    else -> {
                        Text(
                            text = "${quest.currentProgress}/${quest.targetCount}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2E7D32)
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { quest.progressRatio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = when {
                    quest.isClaimed -> Color(0xFF66BB6A)
                    quest.canClaim -> Color(0xFFFFA000)
                    else -> Color(0xFF2E7D32)
                },
                trackColor = Color(0xFFE0E0E0)
            )
        }
    }
}
