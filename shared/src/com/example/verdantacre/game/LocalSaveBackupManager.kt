package com.example.verdantacre.game

import com.example.verdantacre.getCurrentTimeMillis
import com.example.verdantacre.model.*
import com.example.verdantacre.readStorage
import com.example.verdantacre.writeStorage

object LocalSaveBackupManager {

    fun exportBackupPayload(state: GameState): String {
        val builder = StringBuilder()
        builder.appendLine("VERDANT_ACRE_BACKUP_V2")
        builder.appendLine("COINS:${state.player.coins}")
        builder.appendLine("XP:${state.player.xp}")
        builder.appendLine("LEVEL:${state.player.level}")
        builder.appendLine("TIER:${state.player.tier}")
        builder.appendLine("CROPS_SOLD:${state.player.totalCropsSold}")
        builder.appendLine("SEASON:${state.season.name}")
        builder.appendLine("SILO_LEVEL:${state.silo.level}")
        builder.appendLine("SILO_MAX:${state.silo.maxCapacity}")

        val storageEntries = state.silo.storage.entries.joinToString(",") { "${it.key}:${it.value}" }
        builder.appendLine("SILO_STORAGE:$storageEntries")

        val squareNames = state.farmSquares.joinToString(",") { it.direction.name }
        builder.appendLine("FARM_SQUARES:$squareNames")

        val tileEntries = buildList {
            for (square in state.farmSquares) {
                for (row in square.tiles) {
                    for (tile in row) {
                        when (val struct = tile.structure) {
                            is TileStructure.Empty -> Unit
                            is TileStructure.CropPlot -> {
                                val crop = struct.crop
                                if (crop != null) {
                                    val wateredFlag = if (struct.isWatered) 1 else 0
                                    add("${tile.squareIndex},${tile.x},${tile.y},CROP,${crop.id},${struct.growthProgressSec},$wateredFlag")
                                } else {
                                    add("${tile.squareIndex},${tile.x},${tile.y},CROP")
                                }
                            }
                            is TileStructure.AnimalPen -> {
                                val animal = struct.animal
                                if (animal != null) {
                                    add("${tile.squareIndex},${tile.x},${tile.y},ANIMAL,${animal.id},${struct.produceProgressSec}")
                                } else {
                                    add("${tile.squareIndex},${tile.x},${tile.y},ANIMAL")
                                }
                            }
                            is TileStructure.Sprinkler -> {
                                add("${tile.squareIndex},${tile.x},${tile.y},SPRINKLER,${struct.range}")
                            }
                            is TileStructure.SiloBuilding -> {
                                add("${tile.squareIndex},${tile.x},${tile.y},SILO")
                            }
                        }
                    }
                }
            }
        }
        builder.appendLine("FARM_TILES:${tileEntries.joinToString(";")}")
        builder.appendLine("TIMESTAMP:${getCurrentTimeMillis()}")
        return builder.toString()
    }

    fun exportSaveToFile(state: GameState): String {
        val payload = exportBackupPayload(state)
        writeStorage("farm_backup", payload)
        return payload
    }

    fun importSaveFromPayload(payloadText: String): Result<GameState> {
        return try {
            val lines = payloadText.lines().map { it.trim() }.filter { it.isNotBlank() }
            if (lines.isEmpty() || !lines[0].startsWith("VERDANT_ACRE_BACKUP")) {
                return Result.failure(IllegalArgumentException("Invalid farm backup file format"))
            }

            var coins = 500L
            var xp = 0L
            var level = 0
            var tier = 0
            var cropsSold = 0
            var season = Season.SPRING
            var siloLevel = 1
            var siloMax = 50
            val storageMap = mutableMapOf<String, Int>()
            var ts = 0L

            var hasFarmLayout = false
            val parsedDirections = mutableListOf<SquareDirection>()
            val parsedTileOverrides = mutableMapOf<Int, MutableMap<Pair<Int, Int>, TileStructure>>()

            for (line in lines) {
                val parts = line.split(":", limit = 2)
                if (parts.size == 2) {
                    when (parts[0]) {
                        "COINS" -> coins = parts[1].toLongOrNull() ?: 500L
                        "XP" -> xp = parts[1].toLongOrNull() ?: 0L
                        "LEVEL" -> level = parts[1].toIntOrNull() ?: 0
                        "TIER" -> tier = parts[1].toIntOrNull() ?: 0
                        "CROPS_SOLD" -> cropsSold = parts[1].toIntOrNull() ?: 0
                        "SEASON" -> season = try { Season.valueOf(parts[1]) } catch (_: Exception) { Season.SPRING }
                        "SILO_LEVEL" -> siloLevel = parts[1].toIntOrNull() ?: 1
                        "SILO_MAX" -> siloMax = parts[1].toIntOrNull() ?: 50
                        "SILO_STORAGE" -> {
                            val items = parts[1].split(",")
                            for (item in items) {
                                val sub = item.split(":", limit = 2)
                                if (sub.size == 2) {
                                    val count = sub[1].toIntOrNull() ?: 0
                                    if (count > 0) storageMap[sub[0]] = count
                                }
                            }
                        }
                        "FARM_SQUARES" -> {
                            hasFarmLayout = true
                            if (parts[1].isNotBlank()) {
                                for (dirName in parts[1].split(",")) {
                                    val dir = try {
                                        SquareDirection.valueOf(dirName.trim())
                                    } catch (_: Exception) {
                                        null
                                    }
                                    if (dir != null && dir !in parsedDirections) {
                                        parsedDirections.add(dir)
                                    }
                                }
                            }
                        }
                        "FARM_TILES" -> {
                            hasFarmLayout = true
                            if (parts[1].isNotBlank()) {
                                for (entry in parts[1].split(";")) {
                                    if (entry.isBlank()) continue
                                    val tokens = entry.split(",")
                                    if (tokens.size < 4) continue
                                    val sqIdx = tokens[0].toIntOrNull() ?: continue
                                    val x = tokens[1].toIntOrNull() ?: continue
                                    val y = tokens[2].toIntOrNull() ?: continue
                                    val dir = SquareDirection.entries.firstOrNull { it.index == sqIdx } ?: continue
                                    if (x !in 0 until FarmGridConfig.SQUARE_SIZE || y !in 0 until FarmGridConfig.SQUARE_SIZE) {
                                        continue
                                    }

                                    val structure: TileStructure = when (tokens[3]) {
                                        "CROP" -> {
                                            val cropId = tokens.getOrNull(4)?.takeIf { it.isNotBlank() }
                                            val crop = cropId?.let { CropCatalog.getCropById(it) }
                                            if (crop != null) {
                                                val progress = tokens.getOrNull(5)
                                                    ?.toFloatOrNull()
                                                    ?.takeIf { !it.isNaN() }
                                                    ?.coerceIn(0f, crop.growthTimeSeconds.toFloat())
                                                    ?: 0f
                                                val isWatered = tokens.getOrNull(6)
                                                    ?.let { it == "1" || it.equals("true", ignoreCase = true) }
                                                    ?: false
                                                TileStructure.CropPlot(
                                                    crop = crop,
                                                    growthProgressSec = progress,
                                                    isWatered = isWatered
                                                )
                                            } else {
                                                TileStructure.CropPlot()
                                            }
                                        }
                                        "ANIMAL" -> {
                                            val animalId = tokens.getOrNull(4)?.takeIf { it.isNotBlank() }
                                            val animal = animalId?.let { AnimalCatalog.getAnimalById(it) }
                                            if (animal != null) {
                                                val progress = tokens.getOrNull(5)
                                                    ?.toFloatOrNull()
                                                    ?.takeIf { !it.isNaN() }
                                                    ?.coerceIn(0f, animal.produceTimeSeconds.toFloat())
                                                    ?: 0f
                                                TileStructure.AnimalPen(
                                                    animal = animal,
                                                    produceProgressSec = progress
                                                )
                                            } else {
                                                TileStructure.AnimalPen()
                                            }
                                        }
                                        "SPRINKLER" -> {
                                            val range = tokens.getOrNull(4)?.toIntOrNull()?.coerceAtLeast(1) ?: 1
                                            TileStructure.Sprinkler(range = range)
                                        }
                                        "SILO" -> TileStructure.SiloBuilding
                                        else -> continue
                                    }

                                    if (dir !in parsedDirections) {
                                        parsedDirections.add(dir)
                                    }
                                    parsedTileOverrides.getOrPut(sqIdx) { mutableMapOf() }[x to y] = structure
                                }
                            }
                        }
                        "TIMESTAMP" -> ts = parts[1].toLongOrNull() ?: 0L
                    }
                }
            }

            val restoredSquares = if (!hasFarmLayout) {
                listOf(FarmGridConfig.createDefaultSquare(SquareDirection.CENTER))
            } else {
                val directions = if (parsedDirections.isEmpty()) listOf(SquareDirection.CENTER) else parsedDirections
                directions.map { dir ->
                    val overrides = parsedTileOverrides[dir.index].orEmpty()
                    val grid = List(FarmGridConfig.SQUARE_SIZE) { y ->
                        List(FarmGridConfig.SQUARE_SIZE) { x ->
                            FarmTile(
                                squareIndex = dir.index,
                                x = x,
                                y = y,
                                structure = overrides[x to y] ?: TileStructure.Empty
                            )
                        }
                    }
                    FarmSquare(dir, grid)
                }
            }

            val restoredState = GameState(
                player = Player(coins = coins, xp = xp, level = level, tier = tier, totalCropsSold = cropsSold),
                farmSquares = restoredSquares,
                season = season,
                silo = Silo(level = siloLevel, maxCapacity = siloMax, storage = storageMap),
                toastMessage = "Farm progress restored successfully from backup!",
                lastSavedTimestampMillis = if (ts > 0L) ts else getCurrentTimeMillis()
            )
            Result.success(restoredState)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun importSaveFromFile(): Result<GameState> {
        val payload = readStorage("farm_backup")
        if (payload == null || payload.isBlank()) {
            return Result.failure(IllegalStateException("No local farm backup file found! Export a backup first."))
        }
        return importSaveFromPayload(payload)
    }

    fun createDefaultInitialState(): GameState {
        return GameState(
            player = Player(coins = 500, xp = 0, level = 0, tier = 0, totalCropsSold = 0),
            farmSquares = listOf(FarmGridConfig.createDefaultSquare(SquareDirection.CENTER)),
            season = Season.SPRING,
            seasonTimerSeconds = SeasonConfig.SEASON_DURATION_SECONDS,
            silo = Silo(),
            selectedTile = null,
            isPlantPickerOpen = false,
            isBuildMenuOpen = false,
            isSiloDialogOpen = false,
            isPrestigeDialogOpen = false,
            offlineWelcomeResult = null,
            toastMessage = "Local farm has been reset to default start!",
            lastSavedTimestampMillis = getCurrentTimeMillis()
        )
    }
}
