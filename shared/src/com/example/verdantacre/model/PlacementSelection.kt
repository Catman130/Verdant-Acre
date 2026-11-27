package com.example.verdantacre.model

import com.example.verdantacre.game.BuildingType

sealed interface PlacementSelection {
    data class PlantCrop(val crop: Crop) : PlacementSelection
    data class AddAnimal(val animal: Animal) : PlacementSelection
    data class Build(val buildingType: BuildingType) : PlacementSelection
    data class Move(val sourceTile: FarmTile? = null) : PlacementSelection
    object Demolish : PlacementSelection
}
