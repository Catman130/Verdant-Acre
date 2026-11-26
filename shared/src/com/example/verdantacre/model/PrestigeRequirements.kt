package com.example.verdantacre.model

data class PrestigeRequirements(
    val requiredGold: Long,
    val requiredCropsSold: Int,
    val requiredFarmSquares: Int,
    val requiredPlayerLevel: Int
) {
    fun isMet(player: Player, farmSquareCount: Int): Boolean {
        return player.coins >= requiredGold &&
                player.totalCropsSold >= requiredCropsSold &&
                farmSquareCount >= requiredFarmSquares &&
                player.level >= requiredPlayerLevel
    }

    companion object {
        fun forTier(currentTier: Int): PrestigeRequirements {
            return PrestigeRequirements(
                requiredGold = (currentTier + 1) * 2500L,
                requiredCropsSold = (currentTier + 1) * 50,
                requiredFarmSquares = currentTier + 2,
                requiredPlayerLevel = (currentTier + 1) * 10
            )
        }
    }
}
