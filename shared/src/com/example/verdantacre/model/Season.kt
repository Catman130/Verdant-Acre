package com.example.verdantacre.model

import kotlin.random.Random

enum class Season(val displayName: String, val icon: String) {
    SPRING("Spring", "🌸"),
    SUMMER("Summer", "☀️"),
    AUTUMN("Autumn", "🍂"),
    WINTER("Winter", "❄️");

    fun next(): Season {
        val entries = entries
        return entries[(ordinal + 1) % entries.size]
    }
}

object SeasonConfig {
    const val SEASON_DURATION_SECONDS = 300 // 5 minutes real-time

    /**
     * Rolls for seasonal bonus crops.
     * Applies only to crops.
     * Starts with a 40% chance for 1 crop, 30% for 2nd, 20% for 3rd, 10% for 4th.
     */
    fun rollSeasonalBonusCrops(availableCrops: List<Crop>, random: Random = Random): Set<String> {
        if (availableCrops.isEmpty()) return emptySet()

        val chances = listOf(0.40f, 0.30f, 0.20f, 0.10f)
        val selected = mutableSetOf<String>()
        val shuffledCrops = availableCrops.shuffled(random)

        var cropIdx = 0
        for (chance in chances) {
            if (cropIdx >= shuffledCrops.size) break
            if (random.nextFloat() < chance) {
                selected.add(shuffledCrops[cropIdx].id)
                cropIdx++
            }
        }
        return selected
    }
}
