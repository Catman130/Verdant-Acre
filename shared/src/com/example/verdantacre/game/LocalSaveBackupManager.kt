package com.example.verdantacre.game

import com.example.verdantacre.getCurrentLocalDateKey
import com.example.verdantacre.getCurrentTimeMillis
import com.example.verdantacre.model.*
import com.example.verdantacre.readStorage
import com.example.verdantacre.writeStorage

object LocalSaveBackupManager {

    private const val AUTOSAVE_KEY = "autosave"
    private const val MANUAL_BACKUP_KEY = "farm_backup"

    fun exportBackupPayload(
        state: GameState,
        timestampMillis: Long = getCurrentTimeMillis()
    ): String {
        val builder = StringBuilder()
        builder.appendLine("VERDANT_ACRE_BACKUP_V3")
        builder.appendLine("COINS:${state.player.coins}")
        builder.appendLine("XP:${state.player.xp}")
        builder.appendLine("LEVEL:${state.player.level}")
        builder.appendLine("TIER:${state.player.tier}")
        builder.appendLine("CROPS_SOLD:${state.player.totalCropsSold}")
        builder.appendLine("TIER_CROPS_SOLD:${state.player.currentTierCropsSold}")
        builder.appendLine("SEASON:${state.season.name}")
        builder.appendLine("SEASON_TIMER:${state.seasonTimerSeconds}")
        builder.appendLine("BONUS_CROPS:${state.seasonalBonusCrops.joinToString(",")}")

        val storageEntries = state.silo.storage.entries.joinToString(",") { (k, v) -> "$k:$v" }
        builder.appendLine("SILO_STORAGE:$storageEntries")

        builder.appendLine("FARM_SIZE:${state.farmGrid.size}")
        builder.appendLine("FARM_EXPANSION:${state.farmGrid.expansionLevel}")

        val tileEntries = buildList {
            for (row in state.farmGrid.tiles) {
                for (tile in row) {
                    when (val struct = tile.structure) {
                        is TileStructure.Empty -> Unit
                        is TileStructure.CropPlot -> {
                            val crop = struct.crop
                            if (crop != null) {
                                val wateredFlag = if (struct.isWatered) 1 else 0
                                add("${tile.x},${tile.y},CROP,${crop.id},${struct.growthProgressSec},$wateredFlag")
                            } else {
                                add("${tile.x},${tile.y},CROP")
                            }
                        }
                        is TileStructure.AnimalPen -> {
                            val animal = struct.animal
                            if (animal != null) {
                                add("${tile.x},${tile.y},ANIMAL,${animal.id},${struct.produceProgressSec}")
                            } else {
                                add("${tile.x},${tile.y},ANIMAL")
                            }
                        }
                        is TileStructure.Sprinkler -> {
                            add("${tile.x},${tile.y},SPRINKLER,${struct.range}")
                        }
                        is TileStructure.SiloBuilding -> {
                            add("${tile.x},${tile.y},SILO,${struct.level}")
                        }
                    }
                }
            }
        }
        builder.appendLine("FARM_TILES:${tileEntries.joinToString(";")}")
        builder.appendLine("DAILY_QUEST_DATE:${state.dailyQuestBoard.dateKey}")
        val questEntries = state.dailyQuestBoard.quests.joinToString(";") { q ->
            val targetIdToken = q.targetItemId.orEmpty()
            val claimedFlag = if (q.isClaimed) 1 else 0
            "${q.id},${q.type.name},$targetIdToken,${q.targetCount},${q.currentProgress},${q.rewardCoins},$claimedFlag"
        }
        builder.appendLine("DAILY_QUESTS:$questEntries")
        builder.appendLine("TIMESTAMP:$timestampMillis")
        return builder.toString()
    }

    fun exportSaveToFile(state: GameState): String {
        val payload = exportBackupPayload(state)
        writeStorage(MANUAL_BACKUP_KEY, payload)
        return payload
    }

    fun saveAutoSave(
        state: GameState,
        timestampMillis: Long = getCurrentTimeMillis()
    ): String {
        val payload = exportBackupPayload(state, timestampMillis = timestampMillis)
        writeStorage(AUTOSAVE_KEY, payload)
        return payload
    }

    fun loadAutoSave(): Result<GameState> {
        val payload = readStorage(AUTOSAVE_KEY)
        if (payload.isNullOrBlank()) {
            return Result.failure(IllegalStateException("No autosave found"))
        }
        return importSaveFromPayload(payload).map { it.copy(toastMessage = null) }
    }

    fun importSaveFromPayload(payloadText: String): Result<GameState> {
        return try {
            val lines = payloadText.lineSequence().map { it.trim() }.filter { it.isNotBlank() }.toList()
            if (lines.isEmpty() || !lines[0].startsWith("VERDANT_ACRE_BACKUP")) {
                return Result.failure(IllegalArgumentException("Invalid farm backup file format"))
            }

            val isLegacyV2Format = lines[0] == "VERDANT_ACRE_BACKUP_V2"

            var coins = FarmGridConfig.STARTING_COINS
            var xp = 0L
            var level = 0
            var tier = 0
            var cropsSold = 0
            var tierCropsSold: Int? = null
            var season = Season.SPRING
            var seasonTimerSeconds = SeasonConfig.SEASON_DURATION_SECONDS
            var hasBonusCropsField = false
            val bonusCropsSet = mutableSetOf<String>()
            var legacySiloLevel: Int? = null
            val storageMap = mutableMapOf<String, Int>()
            var ts = 0L

            var farmSize = FarmGridConfig.INITIAL_SIZE
            var farmExpansion: Int? = null
            var hasFarmTiles = false
            var rawFarmTiles = ""
            var dailyQuestDate: String? = null
            var rawDailyQuests = ""

            for (line in lines) {
                val parts = line.split(":", limit = 2)
                if (parts.size == 2) {
                    when (parts[0]) {
                        "COINS" -> coins = parts[1].toLongOrNull() ?: FarmGridConfig.STARTING_COINS
                        "XP" -> xp = parts[1].toLongOrNull() ?: 0L
                        "LEVEL" -> level = parts[1].toIntOrNull() ?: 0
                        "TIER" -> tier = parts[1].toIntOrNull() ?: 0
                        "CROPS_SOLD" -> cropsSold = parts[1].toIntOrNull() ?: 0
                        "TIER_CROPS_SOLD" -> tierCropsSold = parts[1].toIntOrNull()?.coerceAtLeast(0)
                        "SEASON" -> season = try { Season.valueOf(parts[1]) } catch (_: Exception) { Season.SPRING }
                        "SEASON_TIMER" -> {
                            seasonTimerSeconds = parts[1].toIntOrNull()
                                ?.coerceIn(1, SeasonConfig.SEASON_DURATION_SECONDS)
                                ?: SeasonConfig.SEASON_DURATION_SECONDS
                        }
                        "BONUS_CROPS" -> {
                            hasBonusCropsField = true
                            parts[1].split(",")
                                .map { it.trim() }
                                .filter { it.isNotBlank() && CropCatalog.getCropById(it) != null }
                                .forEach { bonusCropsSet.add(it) }
                        }
                        "SILO_LEVEL" -> legacySiloLevel = parts[1].toIntOrNull()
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
                        "FARM_SIZE" -> {
                            val parsed = parts[1].toIntOrNull()
                            if (parsed != null && parsed >= FarmGridConfig.INITIAL_SIZE) {
                                farmSize = parsed.coerceAtMost(
                                    FarmGridConfig.INITIAL_SIZE + (FarmGridConfig.MAX_EXPANSION_LEVEL * 2)
                                )
                            }
                        }
                        "FARM_EXPANSION" -> {
                            farmExpansion = parts[1].toIntOrNull()?.coerceIn(0, FarmGridConfig.MAX_EXPANSION_LEVEL)
                        }
                        "FARM_TILES" -> {
                            hasFarmTiles = true
                            rawFarmTiles = parts[1]
                        }
                        "DAILY_QUEST_DATE" -> dailyQuestDate = parts[1].trim().takeIf { it.isNotBlank() }
                        "DAILY_QUESTS" -> rawDailyQuests = parts[1]
                        "TIMESTAMP" -> ts = parts[1].toLongOrNull() ?: 0L
                    }
                }
            }

            val resolvedExpansion = farmExpansion
                ?: ((farmSize - FarmGridConfig.INITIAL_SIZE) / 2).coerceIn(0, FarmGridConfig.MAX_EXPANSION_LEVEL)
            val resolvedSize = (FarmGridConfig.INITIAL_SIZE + resolvedExpansion * 2).coerceAtLeast(farmSize)

            val parsedOverrides = mutableMapOf<Pair<Int, Int>, TileStructure>()

            if (hasFarmTiles && rawFarmTiles.isNotBlank()) {
                for (entry in rawFarmTiles.split(";")) {
                    if (entry.isBlank()) continue
                    val tokens = entry.split(",")
                    val offset = if (isLegacyV2Format) 1 else 0
                    if (tokens.size < 3 + offset) continue

                    if (isLegacyV2Format) {
                        val sqIdx = tokens[0].toIntOrNull() ?: continue
                        if (sqIdx != 0) continue
                    }

                    val x = tokens[offset].toIntOrNull() ?: continue
                    val y = tokens[offset + 1].toIntOrNull() ?: continue
                    if (x !in 0 until resolvedSize || y !in 0 until resolvedSize) continue

                    val typeToken = tokens[offset + 2]
                    val structure: TileStructure = when (typeToken) {
                        "CROP" -> {
                            val cropId = tokens.getOrNull(offset + 3)?.takeIf { it.isNotBlank() }
                            val crop = cropId?.let { CropCatalog.getCropById(it) }
                            if (crop != null) {
                                val progress = tokens.getOrNull(offset + 4)
                                    ?.toFloatOrNull()
                                    ?.takeIf { !it.isNaN() }
                                    ?.coerceIn(0f, crop.growthTimeSeconds.toFloat())
                                    ?: 0f
                                val isWatered = tokens.getOrNull(offset + 5)
                                    ?.let { it == "1" || it.equals("true", ignoreCase = true) }
                                    ?: false
                                TileStructure.CropPlot(
                                    crop = crop,
                                    growthProgressSec = progress,
                                    isWatered = isWatered,
                                )
                            } else {
                                TileStructure.CropPlot()
                            }
                        }
                        "ANIMAL" -> {
                            val animalId = tokens.getOrNull(offset + 3)?.takeIf { it.isNotBlank() }
                            val animal = animalId?.let { AnimalCatalog.getAnimalById(it) }
                            if (animal != null) {
                                val progress = tokens.getOrNull(offset + 4)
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
                            val range = tokens.getOrNull(offset + 3)?.toIntOrNull()?.coerceAtLeast(1) ?: 1
                            TileStructure.Sprinkler(range = range)
                        }
                        "SILO" -> {
                            val siloLvl = tokens.getOrNull(offset + 3)
                                ?.toIntOrNull()
                                ?.coerceIn(1, SiloConfig.MAX_LEVEL)
                                ?: (legacySiloLevel?.coerceIn(1, SiloConfig.MAX_LEVEL) ?: 1)
                            TileStructure.SiloBuilding(level = siloLvl)
                        }
                        else -> continue
                    }
                    parsedOverrides[x to y] = structure
                }
            } else if (!hasFarmTiles && (legacySiloLevel != null || storageMap.isNotEmpty())) {
                // Legacy V1 payload compatibility: place a silo in center so stored goods remain accessible
                val siloLvl = (legacySiloLevel ?: 1).coerceIn(1, SiloConfig.MAX_LEVEL)
                parsedOverrides[(resolvedSize / 2) to (resolvedSize / 2)] = TileStructure.SiloBuilding(level = siloLvl)
            }

            val baseGrid = FarmGrid(
                size = resolvedSize,
                expansionLevel = resolvedExpansion,
                tiles = List(resolvedSize) { y ->
                    List(resolvedSize) { x ->
                        FarmTile(
                            x = x,
                            y = y,
                            structure = parsedOverrides[x to y] ?: TileStructure.Empty
                        )
                    }
                }
            )
            val restoredGrid = FarmGridConfig.refreshWateredState(baseGrid)

            val resolvedTierCropsSold = tierCropsSold ?: if (tier == 0) cropsSold else 0
            val resolvedBonusCrops = if (hasBonusCropsField) {
                bonusCropsSet.toSet()
            } else {
                SeasonConfig.rollSeasonalBonusCrops(CropCatalog.ALL_CROPS)
            }
            val restoredPlayer = Player(
                coins = coins,
                xp = xp,
                level = level,
                tier = tier,
                totalCropsSold = cropsSold,
                currentTierCropsSold = resolvedTierCropsSold
            )
            val parsedQuests = buildList {
                if (rawDailyQuests.isNotBlank()) {
                    for (entry in rawDailyQuests.split(";")) {
                        if (entry.isBlank()) continue
                        val tokens = entry.split(",")
                        if (tokens.size < 7) continue
                        val questId = tokens[0].trim()
                        val questType = try {
                            DailyQuestType.valueOf(tokens[1].trim())
                        } catch (_: Exception) {
                            continue
                        }
                        val targetItemId = tokens[2].trim().takeIf { it.isNotBlank() }
                        val targetCount = tokens[3].toIntOrNull()?.coerceAtLeast(1) ?: continue
                        val currentProgress = (tokens[4].toIntOrNull() ?: 0).coerceIn(0, targetCount)
                        val rewardCoins = tokens[5].toLongOrNull()?.coerceAtLeast(10L) ?: continue
                        val isClaimed = tokens[6].trim() == "1" || tokens[6].trim().equals("true", ignoreCase = true)
                        val (title, icon) = DailyQuestGenerator.formatTitleForRestoredQuest(
                            type = questType,
                            targetItemId = targetItemId,
                            targetCount = targetCount
                        )
                        add(
                            DailyQuest(
                                id = questId,
                                type = questType,
                                title = title,
                                icon = icon,
                                targetItemId = targetItemId,
                                targetCount = targetCount,
                                currentProgress = currentProgress,
                                rewardCoins = rewardCoins,
                                isClaimed = isClaimed
                            )
                        )
                    }
                }
            }
            val resolvedQuestBoard = if (!dailyQuestDate.isNullOrBlank() && parsedQuests.size == DailyQuestGenerator.DAILY_QUEST_COUNT) {
                DailyQuestBoard(dateKey = dailyQuestDate, quests = parsedQuests)
            } else {
                DailyQuestGenerator.generateForDay(getCurrentLocalDateKey(), restoredPlayer)
            }

            val restoredState = GameState(
                player = restoredPlayer,
                farmGrid = restoredGrid,
                season = season,
                seasonTimerSeconds = seasonTimerSeconds,
                seasonalBonusCrops = resolvedBonusCrops,
                silo = Silo(maxCapacity = restoredGrid.totalSiloCapacity(), storage = storageMap),
                dailyQuestBoard = resolvedQuestBoard,
                toastMessage = "Farm progress restored successfully from backup!",
                lastSavedTimestampMillis = if (ts > 0L) ts else getCurrentTimeMillis()
            )
            Result.success(restoredState)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun importSaveFromFile(): Result<GameState> {
        val payload = readStorage(MANUAL_BACKUP_KEY)
        if (payload.isNullOrBlank()) {
            return Result.failure(IllegalStateException("No local farm backup file found! Export a backup first."))
        }
        return importSaveFromPayload(payload)
    }

    fun createDefaultInitialState(): GameState {
        val starterPlayer = Player(coins = FarmGridConfig.STARTING_COINS, xp = 0, level = 0, tier = 0, totalCropsSold = 0)
        return GameState(
            player = starterPlayer,
            farmGrid = FarmGridConfig.createBlankFarm(),
            season = Season.SPRING,
            seasonTimerSeconds = SeasonConfig.SEASON_DURATION_SECONDS,
            silo = Silo(maxCapacity = 0),
            dailyQuestBoard = DailyQuestGenerator.generateForDay(getCurrentLocalDateKey(), starterPlayer),
            selectedTile = null,
            isPlantPickerOpen = false,
            isAnimalPickerOpen = false,
            isBuildMenuOpen = false,
            isSiloDialogOpen = false,
            isPrestigeDialogOpen = false,
            isDailyQuestsDialogOpen = false,
            isExpandConfirmOpen = false,
            offlineWelcomeResult = null,
            toastMessage = "Local farm has been reset to a blank starter farm!",
            lastSavedTimestampMillis = getCurrentTimeMillis()
        )
    }
}
