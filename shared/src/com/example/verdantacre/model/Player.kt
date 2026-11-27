package com.example.verdantacre.model

data class Player(
    val coins: Long = 1500,
    val xp: Long = 0,
    val level: Int = 0,
    val tier: Int = 0,
    val totalCropsSold: Int = 0,
    val currentTierCropsSold: Int = 0
) {
    val maxLevelForTier: Int get() = (tier + 1) * 10
    val xpForNextLevel: Long get() = (level + 1) * 100L
    val levelProgressRatio: Float get() = (xp.toFloat() / xpForNextLevel).coerceIn(0f, 1f)

    val requiredCropTier: Int get() = tier.coerceAtMost(CropCatalog.MAX_CROP_TIER)
    val cropSellBonusMultiplier: Float get() = 1.0f + (tier * 0.20f)
    val speedBonusMultiplier: Float get() = 1.0f + (tier * 0.15f)

    fun addXp(amount: Int): Player {
        val maxLevel = maxLevelForTier
        if (level >= maxLevel) {
            return copy(xp = (xp + amount).coerceAtMost(xpForNextLevel))
        }

        var currentXp = xp + amount
        var currentLevel = level
        var requiredXp = (currentLevel + 1) * 100L

        while (currentXp >= requiredXp && currentLevel < maxLevel) {
            currentXp -= requiredXp
            currentLevel++
            requiredXp = (currentLevel + 1) * 100L
        }

        if (currentLevel >= maxLevel) {
            currentLevel = maxLevel
            currentXp = currentXp.coerceAtMost((maxLevel + 1) * 100L)
        }

        return copy(xp = currentXp, level = currentLevel)
    }

    fun addCoins(amount: Long): Player {
        return copy(coins = (coins + amount).coerceAtLeast(0))
    }

    fun spendCoins(amount: Long): Player {
        if (coins < amount) return this
        return copy(coins = coins - amount)
    }

    fun canAfford(amount: Long): Boolean = coins >= amount

    fun incrementCropsSold(count: Int, cropTier: Int = requiredCropTier): Player {
        if (count <= 0) return this
        val tierIncrement = if (cropTier == requiredCropTier) count else 0
        return copy(
            totalCropsSold = totalCropsSold + count,
            currentTierCropsSold = currentTierCropsSold + tierIncrement
        )
    }

    fun levelUpTier(goldCost: Long): Player {
        if (!canAfford(goldCost)) return this
        return copy(
            coins = coins - goldCost,
            tier = tier + 1,
            currentTierCropsSold = 0
        )
    }
}
