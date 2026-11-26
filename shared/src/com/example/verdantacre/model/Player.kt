package com.example.verdantacre.model

data class Player(
    val coins: Long = 500,
    val xp: Long = 0,
    val level: Int = 0
) {
    val xpForNextLevel: Long get() = (level + 1) * 100L
    val levelProgressRatio: Float get() = (xp.toFloat() / xpForNextLevel).coerceIn(0f, 1f)

    fun addXp(amount: Int): Player {
        var currentXp = xp + amount
        var currentLevel = level
        var requiredXp = (currentLevel + 1) * 100L

        while (currentXp >= requiredXp) {
            currentXp -= requiredXp
            currentLevel++
            requiredXp = (currentLevel + 1) * 100L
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
}
