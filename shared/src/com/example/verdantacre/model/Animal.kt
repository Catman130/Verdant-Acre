package com.example.verdantacre.model

data class Animal(
    val id: String,
    val name: String,
    val tier: Int,
    val itemIndex: Int,
    val unlockLevel: Int,
    val produceTimeSeconds: Int,
    val productName: String,
    val baseSellPrice: Int,
    val icon: String,
    val buyCost: Long = (baseSellPrice * 5L).coerceAtLeast(50L)
) {
    val xpReward: Int get() = (baseSellPrice * 0.4).toInt().coerceAtLeast(1)
}

object AnimalCatalog {
    val ALL_ANIMALS: List<Animal> = listOf(
        // Base Tier (Tier 0): unlock levels 0, 2, 4, 6, 8, 10
        Animal("chicken", "Chicken", tier = 0, itemIndex = 0, unlockLevel = 0, produceTimeSeconds = 10, productName = "Egg", baseSellPrice = 15, icon = "🐔"),
        Animal("duck", "Duck", tier = 0, itemIndex = 1, unlockLevel = 2, produceTimeSeconds = 18, productName = "Duck Egg", baseSellPrice = 32, icon = "🦆"),
        Animal("rabbit", "Rabbit", tier = 0, itemIndex = 2, unlockLevel = 4, produceTimeSeconds = 25, productName = "Rabbit Fur", baseSellPrice = 55, icon = "🐰"),
        Animal("goat", "Goat", tier = 0, itemIndex = 3, unlockLevel = 6, produceTimeSeconds = 35, productName = "Goat Milk", baseSellPrice = 95, icon = "🐐"),
        Animal("sheep", "Sheep", tier = 0, itemIndex = 4, unlockLevel = 8, produceTimeSeconds = 50, productName = "Wool", baseSellPrice = 150, icon = "🐑"),
        Animal("cow", "Cow", tier = 0, itemIndex = 5, unlockLevel = 10, produceTimeSeconds = 65, productName = "Milk", baseSellPrice = 220, icon = "🐮"),

        // Tier 1: unlock levels 10, 12, 14, 16, 18, 20
        Animal("pig", "Pig", tier = 1, itemIndex = 0, unlockLevel = 10, produceTimeSeconds = 80, productName = "Truffle Sniff", baseSellPrice = 300, icon = "🐷"),
        Animal("alpaca", "Alpaca", tier = 1, itemIndex = 1, unlockLevel = 12, produceTimeSeconds = 100, productName = "Alpaca Fleece", baseSellPrice = 400, icon = "🦙"),
        Animal("turkey", "Turkey", tier = 1, itemIndex = 2, unlockLevel = 14, produceTimeSeconds = 120, productName = "Fancy Feather", baseSellPrice = 500, icon = "🦃"),
        Animal("bee", "Honey Bee", tier = 1, itemIndex = 3, unlockLevel = 16, produceTimeSeconds = 140, productName = "Honey Jar", baseSellPrice = 620, icon = "🐝"),
        Animal("goose", "Goose", tier = 1, itemIndex = 4, unlockLevel = 18, produceTimeSeconds = 160, productName = "Goose Down", baseSellPrice = 780, icon = "🪿"),
        Animal("horse", "Horse", tier = 1, itemIndex = 5, unlockLevel = 20, produceTimeSeconds = 190, productName = "Horseshoe", baseSellPrice = 950, icon = "🐴"),

        // Tier 2: unlock levels 20, 22, 24, 26, 28, 30
        Animal("silkworm", "Silkworm", tier = 2, itemIndex = 0, unlockLevel = 20, produceTimeSeconds = 210, productName = "Silk Thread", baseSellPrice = 1200, icon = "🐛"),
        Animal("peacock", "Peacock", tier = 2, itemIndex = 1, unlockLevel = 22, produceTimeSeconds = 240, productName = "Peacock Plume", baseSellPrice = 1500, icon = "🦚"),
        Animal("ostrich", "Ostrich", tier = 2, itemIndex = 2, unlockLevel = 24, produceTimeSeconds = 270, productName = "Giant Egg", baseSellPrice = 1800, icon = "🦩"),
        Animal("llama", "Llama", tier = 2, itemIndex = 3, unlockLevel = 26, produceTimeSeconds = 300, productName = "Llama Wool", baseSellPrice = 2200, icon = "🦙"),
        Animal("fish_pond", "Trout Pond", tier = 2, itemIndex = 4, unlockLevel = 28, produceTimeSeconds = 330, productName = "Fresh Trout", baseSellPrice = 2600, icon = "🐟"),
        Animal("mushroom_cow", "Mooshroom", tier = 2, itemIndex = 5, unlockLevel = 30, produceTimeSeconds = 370, productName = "Mushroom Stew", baseSellPrice = 3200, icon = "🍄"),

        // Tier 3: unlock levels 30, 32, 34, 36, 38, 40
        Animal("golden_hen", "Golden Hen", tier = 3, itemIndex = 0, unlockLevel = 30, produceTimeSeconds = 410, productName = "Golden Egg", baseSellPrice = 4000, icon = "✨"),
        Animal("crystal_goat", "Crystal Goat", tier = 3, itemIndex = 1, unlockLevel = 32, produceTimeSeconds = 450, productName = "Crystal Milk", baseSellPrice = 5000, icon = "💎"),
        Animal("phoenix", "Phoenix", tier = 3, itemIndex = 2, unlockLevel = 34, produceTimeSeconds = 500, productName = "Phoenix Feather", baseSellPrice = 6200, icon = "🔥"),
        Animal("dragon", "Celestial Dragon", tier = 3, itemIndex = 3, unlockLevel = 36, produceTimeSeconds = 560, productName = "Star Essence", baseSellPrice = 7800, icon = "🐲"),
        Animal("rainbow_sheep", "Rainbow Sheep", tier = 3, itemIndex = 4, unlockLevel = 38, produceTimeSeconds = 620, productName = "Prismatic Wool", baseSellPrice = 9600, icon = "🌈"),
        Animal("truffle_pig", "Truffle Hog", tier = 3, itemIndex = 5, unlockLevel = 40, produceTimeSeconds = 740, productName = "Royal Truffle", baseSellPrice = 12500, icon = "👑")
    )

    fun getAnimalById(id: String): Animal? = ALL_ANIMALS.firstOrNull { it.id == id }
    fun getAnimalsForTier(tier: Int): List<Animal> = ALL_ANIMALS.filter { it.tier == tier }
}
