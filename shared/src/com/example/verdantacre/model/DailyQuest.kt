package com.example.verdantacre.model

import kotlin.math.roundToLong
import kotlin.random.Random

enum class DailyQuestType {
    PLANT_CROPS,
    HARVEST_CROPS,
    HARVEST_SPECIFIC_CROP,
    HARVEST_ANIMAL_PRODUCTS,
    SELL_ITEMS,
    EARN_COINS
}

data class DailyQuest(
    val id: String,
    val type: DailyQuestType,
    val title: String,
    val icon: String,
    val targetItemId: String? = null,
    val targetCount: Int,
    val currentProgress: Int = 0,
    val rewardCoins: Long,
    val isClaimed: Boolean = false
) {
    val isCompleted: Boolean get() = currentProgress >= targetCount
    val canClaim: Boolean get() = isCompleted && !isClaimed
    val progressRatio: Float
        get() = if (targetCount <= 0) 1f else (currentProgress.toFloat() / targetCount.toFloat()).coerceIn(0f, 1f)

    fun withAddedProgress(delta: Int): DailyQuest {
        if (delta <= 0 || isClaimed) return this
        val next = (currentProgress + delta).coerceAtMost(targetCount)
        return if (next == currentProgress) this else copy(currentProgress = next)
    }

    fun markClaimed(): DailyQuest = if (canClaim) copy(isClaimed = true) else this
}

data class DailyQuestBoard(
    val dateKey: String,
    val quests: List<DailyQuest>
) {
    val unclaimedCompletedCount: Int get() = quests.count { it.canClaim }
    val allClaimed: Boolean get() = quests.isNotEmpty() && quests.all { it.isClaimed }

    fun updateQuests(transform: (DailyQuest) -> DailyQuest): DailyQuestBoard {
        var changed = false
        val updated = quests.map { q ->
            val next = transform(q)
            if (next != q) changed = true
            next
        }
        return if (changed) copy(quests = updated) else this
    }
}

object DailyQuestGenerator {
    const val DAILY_QUEST_COUNT = 3

    fun generateForDay(
        dateKey: String,
        player: Player,
        random: Random = Random.Default
    ): DailyQuestBoard {
        val unlockedCrops = CropCatalog.ALL_CROPS.filter { player.level >= it.unlockLevel }
            .ifEmpty { listOf(CropCatalog.ALL_CROPS.first()) }
        val unlockedAnimals = AnimalCatalog.ALL_ANIMALS.filter { player.level >= it.unlockLevel }
            .ifEmpty { listOf(AnimalCatalog.ALL_ANIMALS.first()) }

        // Reward scaling based on player tier & level so daily gold stays exciting
        val tierScale = when (player.tier) {
            0 -> 1.0
            1 -> 3.0
            2 -> 8.0
            else -> 20.0
        }
        val levelScale = 1.0 + (player.level.coerceAtLeast(0) * 0.12)
        val rewardMultiplier = tierScale * levelScale

        fun scaledGold(baseGold: Long): Long {
            val raw = (baseGold * rewardMultiplier).roundToLong()
            // Round to nearest 10 for clean display
            return ((raw + 5L) / 10L) * 10L
        }

        // Build candidate quest templates and pick 3 distinct types randomly
        val candidateTypes = DailyQuestType.entries.shuffled(random).take(DAILY_QUEST_COUNT)

        val quests = candidateTypes.mapIndexed { idx, type ->
            val questId = "${dateKey}_q${idx + 1}_${type.name.lowercase()}"
            when (type) {
                DailyQuestType.PLANT_CROPS -> {
                    val count = listOf(4, 6, 8, 10)[random.nextInt(4)]
                    DailyQuest(
                        id = questId,
                        type = type,
                        title = "Plant $count crops",
                        icon = "🌱",
                        targetCount = count,
                        rewardCoins = scaledGold(count * 30L)
                    )
                }
                DailyQuestType.HARVEST_CROPS -> {
                    val count = listOf(4, 6, 8, 10)[random.nextInt(4)]
                    DailyQuest(
                        id = questId,
                        type = type,
                        title = "Harvest $count crops",
                        icon = "🌾",
                        targetCount = count,
                        rewardCoins = scaledGold(count * 35L)
                    )
                }
                DailyQuestType.HARVEST_SPECIFIC_CROP -> {
                    val chosenCrop = unlockedCrops[random.nextInt(unlockedCrops.size)]
                    val count = listOf(3, 4, 5, 6)[random.nextInt(4)]
                    val baseReward = (chosenCrop.baseSellPrice.toLong() * count * 2L).coerceAtLeast(180L)
                    DailyQuest(
                        id = questId,
                        type = type,
                        title = "Harvest $count ${chosenCrop.name}",
                        icon = chosenCrop.icon,
                        targetItemId = chosenCrop.id,
                        targetCount = count,
                        rewardCoins = ((baseReward + 5L) / 10L) * 10L
                    )
                }
                DailyQuestType.HARVEST_ANIMAL_PRODUCTS -> {
                    val chosenAnimal = unlockedAnimals[random.nextInt(unlockedAnimals.size)]
                    val count = listOf(2, 3, 4)[random.nextInt(3)]
                    val baseReward = (chosenAnimal.baseSellPrice.toLong() * count * 2L).coerceAtLeast(200L)
                    DailyQuest(
                        id = questId,
                        type = type,
                        title = "Collect $count animal goods",
                        icon = chosenAnimal.icon,
                        targetCount = count,
                        rewardCoins = ((baseReward + 5L) / 10L) * 10L
                    )
                }
                DailyQuestType.SELL_ITEMS -> {
                    val count = listOf(5, 8, 10, 12)[random.nextInt(4)]
                    DailyQuest(
                        id = questId,
                        type = type,
                        title = "Sell $count items from Silo",
                        icon = "🧺",
                        targetCount = count,
                        rewardCoins = scaledGold(count * 30L)
                    )
                }
                DailyQuestType.EARN_COINS -> {
                    val baseTarget = listOf(120, 180, 250)[random.nextInt(3)]
                    val scaledTarget = ((((baseTarget * rewardMultiplier).roundToLong() + 25L) / 50L) * 50L)
                        .coerceAtLeast(100L)
                        .toInt()
                    DailyQuest(
                        id = questId,
                        type = type,
                        title = "Earn $scaledTarget 🪙 from sales",
                        icon = "💰",
                        targetCount = scaledTarget,
                        rewardCoins = ((scaledTarget * 1.25).roundToLong() / 10L) * 10L
                    )
                }
            }
        }

        return DailyQuestBoard(dateKey = dateKey, quests = quests)
    }

    fun formatTitleForRestoredQuest(
        type: DailyQuestType,
        targetItemId: String?,
        targetCount: Int
    ): Pair<String, String> {
        return when (type) {
            DailyQuestType.PLANT_CROPS -> "Plant $targetCount crops" to "🌱"
            DailyQuestType.HARVEST_CROPS -> "Harvest $targetCount crops" to "🌾"
            DailyQuestType.HARVEST_SPECIFIC_CROP -> {
                val crop = targetItemId?.let { CropCatalog.getCropById(it) }
                val name = crop?.name ?: "crops"
                val icon = crop?.icon ?: "🌾"
                "Harvest $targetCount $name" to icon
            }
            DailyQuestType.HARVEST_ANIMAL_PRODUCTS -> "Collect $targetCount animal goods" to "🥚"
            DailyQuestType.SELL_ITEMS -> "Sell $targetCount items from Silo" to "🧺"
            DailyQuestType.EARN_COINS -> "Earn $targetCount 🪙 from sales" to "💰"
        }
    }
}
