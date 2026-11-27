package com.example.verdantacre.model

sealed interface TileStructure {
    object Empty : TileStructure
    data class CropPlot(
        val crop: Crop? = null,
        val growthProgressSec: Float = 0f,
        val isWatered: Boolean = false
    ) : TileStructure {
        val isPlanted: Boolean get() = crop != null
        val isReadyForHarvest: Boolean get() = crop != null && growthProgressSec >= crop.growthTimeSeconds
        val growthRatio: Float get() = crop?.let { (growthProgressSec / it.growthTimeSeconds).coerceIn(0f, 1f) } ?: 0f
    }

    data class AnimalPen(
        val animal: Animal? = null,
        val produceProgressSec: Float = 0f
    ) : TileStructure {
        val hasAnimal: Boolean get() = animal != null
        val isReadyForHarvest: Boolean get() = animal != null && produceProgressSec >= animal.produceTimeSeconds
        val produceRatio: Float get() = animal?.let { (produceProgressSec / it.produceTimeSeconds).coerceIn(0f, 1f) } ?: 0f
    }

    data class Sprinkler(val range: Int = 1) : TileStructure
    object SiloBuilding : TileStructure
}

data class FarmTile(
    val squareIndex: Int,
    val x: Int, // 0..4
    val y: Int, // 0..4
    val structure: TileStructure = TileStructure.Empty
)

enum class SquareDirection(val index: Int, val label: String, val offsetX: Int, val offsetY: Int) {
    CENTER(0, "Center Plot", 0, 0),
    NORTH(1, "North Expansion", 0, -1),
    EAST(2, "East Expansion", 1, 0),
    SOUTH(3, "South Expansion", 0, 1),
    WEST(4, "West Expansion", -1, 0);

    companion object {
        fun fromIndex(index: Int): SquareDirection = entries.firstOrNull { it.index == index } ?: CENTER
    }
}

data class FarmSquare(
    val direction: SquareDirection,
    val tiles: List<List<FarmTile>> // 5x5 grid
)

object FarmGridConfig {
    const val SQUARE_SIZE = 5

    fun createDefaultSquare(direction: SquareDirection): FarmSquare {
        val grid = List(SQUARE_SIZE) { y ->
            List(SQUARE_SIZE) { x ->
                FarmTile(
                    squareIndex = direction.index,
                    x = x,
                    y = y,
                    structure = if (direction == SquareDirection.CENTER && x == 2 && y == 2) {
                        TileStructure.SiloBuilding
                    } else if (direction == SquareDirection.CENTER && (x in 1..3 && y in 1..3) && !(x == 2 && y == 2)) {
                        TileStructure.CropPlot()
                    } else {
                        TileStructure.Empty
                    }
                )
            }
        }
        return FarmSquare(direction, grid)
    }

    fun getExpansionCost(unlockedSquareCount: Int): Long {
        return unlockedSquareCount * 500L
    }

    fun getBuildingCost(structure: TileStructure): Long = when (structure) {
        is TileStructure.CropPlot -> 50L
        is TileStructure.AnimalPen -> 150L
        is TileStructure.Sprinkler -> 300L
        is TileStructure.SiloBuilding -> 400L
        is TileStructure.Empty -> 0L
    }

    fun getDemolishRefund(structure: TileStructure): Long = getBuildingCost(structure) / 2
}
