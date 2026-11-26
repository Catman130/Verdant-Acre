package com.example.verdantacre.game

import com.example.verdantacre.model.*

data class OfflineSimulationResult(
    val elapsedSeconds: Int,
    val seasonsPassed: Int,
    val finalSeason: Season,
    val finalSeasonTimerSec: Int,
    val finalBonusCrops: Set<String>,
    val finalSquares: List<FarmSquare>,
    val finalSilo: Silo,
    val cropsHarvested: Int,
    val animalProductsHarvested: Int,
    val xpEarned: Int
)

object OfflineProgressManager {

    fun processOfflineTime(
        initialSquares: List<FarmSquare>,
        initialSeason: Season,
        initialSeasonTimerSec: Int,
        initialBonusCrops: Set<String>,
        initialSilo: Silo,
        elapsedSeconds: Int,
        speedBonusMultiplier: Float = 1.0f
    ): OfflineSimulationResult {
        if (elapsedSeconds <= 0) {
            return OfflineSimulationResult(
                elapsedSeconds = 0,
                seasonsPassed = 0,
                finalSeason = initialSeason,
                finalSeasonTimerSec = initialSeasonTimerSec,
                finalBonusCrops = initialBonusCrops,
                finalSquares = initialSquares,
                finalSilo = initialSilo,
                cropsHarvested = 0,
                animalProductsHarvested = 0,
                xpEarned = 0
            )
        }

        var currentSquares = initialSquares
        var currentSeason = initialSeason
        var currentSeasonTimerSec = initialSeasonTimerSec
        var currentBonusCrops = initialBonusCrops
        val currentSilo = initialSilo

        var seasonsPassed = 0
        val cropsHarvestedCount = 0
        val animalProductsCount = 0
        val xpEarned = 0

        val maxStep = elapsedSeconds.coerceAtMost(86400) // Cap at 24 hours simulation max

        // Build sprinkler coverage map
        fun getWateredMap(squares: List<FarmSquare>): Set<Pair<Int, Pair<Int, Int>>> {
            val wateredTiles = mutableSetOf<Pair<Int, Pair<Int, Int>>>()
            for (square in squares) {
                for (row in square.tiles) {
                    for (tile in row) {
                        if (tile.structure is TileStructure.Sprinkler) {
                            val range = tile.structure.range
                            for (dy in -range..range) {
                                for (dx in -range..range) {
                                    val nx = tile.x + dx
                                    val ny = tile.y + dy
                                    if (nx in 0 until FarmGridConfig.SQUARE_SIZE && ny in 0 until FarmGridConfig.SQUARE_SIZE) {
                                        wateredTiles.add(tile.squareIndex to (nx to ny))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            return wateredTiles
        }

        var remaining = maxStep
        while (remaining > 0) {
            val step = 1
            remaining -= step

            // Update season countdown
            currentSeasonTimerSec -= step
            if (currentSeasonTimerSec <= 0) {
                currentSeasonTimerSec = SeasonConfig.SEASON_DURATION_SECONDS
                currentSeason = currentSeason.next()
                seasonsPassed++
                currentBonusCrops = SeasonConfig.rollSeasonalBonusCrops(CropCatalog.ALL_CROPS)
            }

            val wateredMap = getWateredMap(currentSquares)

            // Update tiles
            currentSquares = currentSquares.map { square ->
                val newTiles = square.tiles.map { row ->
                    row.map { tile ->
                        val newStructure = when (val struct = tile.structure) {
                            is TileStructure.CropPlot -> {
                                if (struct.crop != null) {
                                    val isWatered = wateredMap.contains(tile.squareIndex to (tile.x to tile.y))
                                    val baseSpeed = if (isWatered) 2.0f else 1.0f
                                    val growthSpeed = baseSpeed * speedBonusMultiplier
                                    val newProgress = struct.growthProgressSec + (step * growthSpeed)
                                    struct.copy(
                                        growthProgressSec = newProgress.coerceAtMost(struct.crop.growthTimeSeconds.toFloat()),
                                        isWatered = isWatered
                                    )
                                } else struct
                            }
                            is TileStructure.AnimalPen -> {
                                if (struct.animal != null) {
                                    val produceSpeed = 1.0f * speedBonusMultiplier
                                    val newProgress = struct.produceProgressSec + (step * produceSpeed)
                                    struct.copy(
                                        produceProgressSec = newProgress.coerceAtMost(struct.animal.produceTimeSeconds.toFloat())
                                    )
                                } else struct
                            }
                            else -> struct
                        }
                        tile.copy(structure = newStructure)
                    }
                }
                square.copy(tiles = newTiles)
            }
        }

        return OfflineSimulationResult(
            elapsedSeconds = elapsedSeconds,
            seasonsPassed = seasonsPassed,
            finalSeason = currentSeason,
            finalSeasonTimerSec = currentSeasonTimerSec,
            finalBonusCrops = currentBonusCrops,
            finalSquares = currentSquares,
            finalSilo = currentSilo,
            cropsHarvested = cropsHarvestedCount,
            animalProductsHarvested = animalProductsCount,
            xpEarned = xpEarned
        )
    }
}
