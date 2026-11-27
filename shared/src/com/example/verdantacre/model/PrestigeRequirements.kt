package com.example.verdantacre.model

data class PrestigeRequirements(
    val requiredGold: Long,
    val requiredCropsSold: Int,
    val requiredCropTier: Int,
    val requiredExpansionLevel: Int,
    val requiredPlayerLevel: Int
) {
    val requiredFarmSize: Int
        get() = FarmGridConfig.INITIAL_SIZE + (requiredExpansionLevel * 2)

    fun isMet(player: Player, farmExpansionLevel: Int): Boolean {
        return player.coins >= requiredGold &&
                player.currentTierCropsSold >= requiredCropsSold &&
                farmExpansionLevel >= requiredExpansionLevel &&
                player.level >= requiredPlayerLevel
    }

    companion object {
        fun forTier(currentTier: Int): PrestigeRequirements {
            return PrestigeRequirements(
                requiredGold = (currentTier + 1) * 2500L,
                requiredCropsSold = (currentTier + 1) * 50,
                requiredCropTier = currentTier.coerceAtMost(CropCatalog.MAX_CROP_TIER),
                requiredExpansionLevel = (currentTier + 1).coerceAtMost(FarmGridConfig.MAX_EXPANSION_LEVEL),
                requiredPlayerLevel = (currentTier + 1) * 10
            )
        }
    }
}
