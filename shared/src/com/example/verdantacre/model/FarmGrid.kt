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

    data class SiloBuilding(val level: Int = 1) : TileStructure {
        val capacity: Int get() = SiloConfig.capacityForLevel(level)
        val isMaxLevel: Boolean get() = level >= SiloConfig.MAX_LEVEL
        val upgradeCost: Long? get() = SiloConfig.upgradeCostFromLevel(level)
        val nextCapacity: Int get() = SiloConfig.capacityForLevel((level + 1).coerceAtMost(SiloConfig.MAX_LEVEL))
    }
}

data class FarmTile(
    val x: Int,
    val y: Int,
    val structure: TileStructure = TileStructure.Empty
)

data class FarmGrid(
    val size: Int = FarmGridConfig.INITIAL_SIZE,
    val expansionLevel: Int = 0,
    val tiles: List<List<FarmTile>>
) {
    val totalTiles: Int get() = size * size
    val canExpand: Boolean get() = expansionLevel < FarmGridConfig.MAX_EXPANSION_LEVEL
    val nextSize: Int get() = size + 2
    val nextExpansionCost: Long get() = FarmGridConfig.getExpansionCost(expansionLevel)

    fun getTile(x: Int, y: Int): FarmTile? = tiles.getOrNull(y)?.getOrNull(x)

    fun allTiles(): List<FarmTile> = tiles.flatten()

    fun totalSiloCapacity(): Int = allTiles().sumOf { tile ->
        (tile.structure as? TileStructure.SiloBuilding)?.capacity ?: 0
    }

    fun siloTiles(): List<FarmTile> = allTiles().filter { it.structure is TileStructure.SiloBuilding }

    fun updateTile(x: Int, y: Int, transform: (FarmTile) -> FarmTile): FarmGrid {
        if (x !in 0 until size || y !in 0 until size) return this
        val updatedTiles = tiles.mapIndexed { rowY, row ->
            if (rowY == y) {
                row.mapIndexed { colX, tile ->
                    if (colX == x) transform(tile) else tile
                }
            } else row
        }
        return copy(tiles = updatedTiles)
    }

    fun swapTiles(fromX: Int, fromY: Int, toX: Int, toY: Int): FarmGrid {
        val fromTile = getTile(fromX, fromY) ?: return this
        val toTile = getTile(toX, toY) ?: return this
        if (fromX == toX && fromY == toY) return this
        val updatedTiles = tiles.mapIndexed { y, row ->
            row.mapIndexed { x, tile ->
                when {
                    x == fromX && y == fromY -> tile.copy(structure = toTile.structure)
                    x == toX && y == toY -> tile.copy(structure = fromTile.structure)
                    else -> tile
                }
            }
        }
        return copy(tiles = updatedTiles)
    }

    fun expand(): FarmGrid {
        if (!canExpand) return this
        val newSize = size + 2
        val newTiles = List(newSize) { newY ->
            List(newSize) { newX ->
                val oldX = newX - 1
                val oldY = newY - 1
                val structure = if (oldX in 0 until size && oldY in 0 until size) {
                    tiles[oldY][oldX].structure
                } else {
                    TileStructure.Empty
                }
                FarmTile(x = newX, y = newY, structure = structure)
            }
        }
        return FarmGrid(
            size = newSize,
            expansionLevel = expansionLevel + 1,
            tiles = newTiles
        )
    }
}

object FarmGridConfig {
    const val INITIAL_SIZE = 5
    const val MAX_EXPANSION_LEVEL = 5 // 5x5 -> 7x7 -> 9x9 -> 11x11 -> 13x13 -> 15x15
    const val STARTING_COINS = 1500L

    fun createBlankFarm(
        size: Int = INITIAL_SIZE,
        expansionLevel: Int = ((size - INITIAL_SIZE) / 2).coerceAtLeast(0)
    ): FarmGrid {
        val safeSize = size.coerceAtLeast(INITIAL_SIZE)
        val grid = List(safeSize) { y ->
            List(safeSize) { x ->
                FarmTile(x = x, y = y, structure = TileStructure.Empty)
            }
        }
        return FarmGrid(size = safeSize, expansionLevel = expansionLevel, tiles = grid)
    }

    fun getExpansionCost(currentExpansionLevel: Int): Long {
        return (currentExpansionLevel + 1) * 500L
    }

    fun getSprinklerAffectedCoordinates(
        farmGrid: FarmGrid,
        sprinklerTile: FarmTile
    ): Set<Pair<Int, Int>> {
        val sprinkler = sprinklerTile.structure as? TileStructure.Sprinkler ?: return emptySet()
        val range = sprinkler.range
        val affected = mutableSetOf<Pair<Int, Int>>()
        for (dy in -range..range) {
            for (dx in -range..range) {
                val nx = sprinklerTile.x + dx
                val ny = sprinklerTile.y + dy
                if (nx in 0 until farmGrid.size && ny in 0 until farmGrid.size) {
                    affected.add(nx to ny)
                }
            }
        }
        return affected
    }

    fun getWateredCoordinates(farmGrid: FarmGrid): Set<Pair<Int, Int>> {
        val watered = mutableSetOf<Pair<Int, Int>>()
        for (row in farmGrid.tiles) {
            for (tile in row) {
                if (tile.structure is TileStructure.Sprinkler) {
                    watered.addAll(getSprinklerAffectedCoordinates(farmGrid, tile))
                }
            }
        }
        return watered
    }

    fun refreshWateredState(farmGrid: FarmGrid): FarmGrid {
        val wateredCoords = getWateredCoordinates(farmGrid)
        val updatedTiles = farmGrid.tiles.map { row ->
            row.map { tile ->
                val struct = tile.structure
                if (struct is TileStructure.CropPlot) {
                    val isWatered = wateredCoords.contains(tile.x to tile.y)
                    if (struct.isWatered != isWatered) {
                        tile.copy(structure = struct.copy(isWatered = isWatered))
                    } else tile
                } else tile
            }
        }
        return farmGrid.copy(tiles = updatedTiles)
    }

    fun getBuildingCost(structure: TileStructure): Long = when (structure) {
        is TileStructure.CropPlot -> 50L
        is TileStructure.AnimalPen -> 150L
        is TileStructure.Sprinkler -> 300L
        is TileStructure.SiloBuilding -> SiloConfig.totalInvestedCost(structure.level)
        is TileStructure.Empty -> 0L
    }

    fun getDemolishRefund(structure: TileStructure): Long = getBuildingCost(structure) / 2
}
