package com.example.verdantacre.model

import kotlin.math.roundToLong

data class Crop(
    val id: String,
    val name: String,
    val tier: Int,
    val itemIndex: Int,
    val unlockLevel: Int,
    val growthTimeSeconds: Int,
    val baseSellPrice: Int,
    val icon: String,
    val seedCost: Long = (baseSellPrice * 0.35).roundToLong().coerceAtLeast(5L)
) {
    val xpReward: Int get() = (baseSellPrice * 0.4).toInt().coerceAtLeast(1)
}

object CropCatalog {
    const val MAX_CROP_TIER = 3

    fun getUnlockLevel(tier: Int, itemIndex: Int): Int {
        return (tier * 10) + (itemIndex * 2)
    }

    val ALL_CROPS: List<Crop> = listOf(
        // Base Tier (Tier 0): unlock levels 0, 2, 4, 6, 8, 10
        Crop("wheat", "Wheat", tier = 0, itemIndex = 0, unlockLevel = 0, growthTimeSeconds = 6, baseSellPrice = 12, icon = "🌾"),
        Crop("carrot", "Carrot", tier = 0, itemIndex = 1, unlockLevel = 2, growthTimeSeconds = 12, baseSellPrice = 28, icon = "🥕"),
        Crop("potato", "Potato", tier = 0, itemIndex = 2, unlockLevel = 4, growthTimeSeconds = 20, baseSellPrice = 50, icon = "🥔"),
        Crop("tomato", "Tomato", tier = 0, itemIndex = 3, unlockLevel = 6, growthTimeSeconds = 30, baseSellPrice = 85, icon = "🍅"),
        Crop("corn", "Corn", tier = 0, itemIndex = 4, unlockLevel = 8, growthTimeSeconds = 45, baseSellPrice = 140, icon = "🌽"),
        Crop("pumpkin", "Pumpkin", tier = 0, itemIndex = 5, unlockLevel = 10, growthTimeSeconds = 60, baseSellPrice = 200, icon = "🎃"),

        // Tier 1: unlock levels 10, 12, 14, 16, 18, 20
        Crop("strawberry", "Strawberry", tier = 1, itemIndex = 0, unlockLevel = 10, growthTimeSeconds = 75, baseSellPrice = 280, icon = "🍓"),
        Crop("onion", "Onion", tier = 1, itemIndex = 1, unlockLevel = 12, growthTimeSeconds = 90, baseSellPrice = 360, icon = "🧅"),
        Crop("broccoli", "Broccoli", tier = 1, itemIndex = 2, unlockLevel = 14, growthTimeSeconds = 110, baseSellPrice = 460, icon = "🥦"),
        Crop("bell_pepper", "Bell Pepper", tier = 1, itemIndex = 3, unlockLevel = 16, growthTimeSeconds = 130, baseSellPrice = 580, icon = "🫑"),
        Crop("eggplant", "Eggplant", tier = 1, itemIndex = 4, unlockLevel = 18, growthTimeSeconds = 150, baseSellPrice = 720, icon = "🍆"),
        Crop("watermelon", "Watermelon", tier = 1, itemIndex = 5, unlockLevel = 20, growthTimeSeconds = 180, baseSellPrice = 900, icon = "🍉"),

        // Tier 2: unlock levels 20, 22, 24, 26, 28, 30
        Crop("sunflower", "Sunflower", tier = 2, itemIndex = 0, unlockLevel = 20, growthTimeSeconds = 200, baseSellPrice = 1100, icon = "🌻"),
        Crop("grape", "Grape", tier = 2, itemIndex = 1, unlockLevel = 22, growthTimeSeconds = 220, baseSellPrice = 1350, icon = "🍇"),
        Crop("pineapple", "Pineapple", tier = 2, itemIndex = 2, unlockLevel = 24, growthTimeSeconds = 250, baseSellPrice = 1650, icon = "🍍"),
        Crop("sugarcane", "Sugarcane", tier = 2, itemIndex = 3, unlockLevel = 26, growthTimeSeconds = 280, baseSellPrice = 2000, icon = "🎋"),
        Crop("cotton", "Cotton", tier = 2, itemIndex = 4, unlockLevel = 28, growthTimeSeconds = 310, baseSellPrice = 2400, icon = "🧶"),
        Crop("coffee", "Coffee Bean", tier = 2, itemIndex = 5, unlockLevel = 30, growthTimeSeconds = 350, baseSellPrice = 3000, icon = "☕"),

        // Tier 3: unlock levels 30, 32, 34, 36, 38, 40
        Crop("dragonfruit", "Dragonfruit", tier = 3, itemIndex = 0, unlockLevel = 30, growthTimeSeconds = 390, baseSellPrice = 3800, icon = "🐲"),
        Crop("cacao", "Cacao", tier = 3, itemIndex = 1, unlockLevel = 32, growthTimeSeconds = 430, baseSellPrice = 4700, icon = "🍫"),
        Crop("truffle_mushroom", "Truffle Mushroom", tier = 3, itemIndex = 2, unlockLevel = 34, growthTimeSeconds = 480, baseSellPrice = 5800, icon = "🍄"),
        Crop("golden_apple", "Golden Apple", tier = 3, itemIndex = 3, unlockLevel = 36, growthTimeSeconds = 540, baseSellPrice = 7200, icon = "🍎"),
        Crop("starfruit", "Starfruit", tier = 3, itemIndex = 4, unlockLevel = 38, growthTimeSeconds = 600, baseSellPrice = 9000, icon = "⭐"),
        Crop("ancient_seed", "Ancient Seed", tier = 3, itemIndex = 5, unlockLevel = 40, growthTimeSeconds = 720, baseSellPrice = 12000, icon = "🔮")
    )

    fun getCropById(id: String): Crop? = ALL_CROPS.firstOrNull { it.id == id }
    fun getCropsForTier(tier: Int): List<Crop> = ALL_CROPS.filter { it.tier == tier }
}
