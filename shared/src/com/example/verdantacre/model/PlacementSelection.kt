package com.example.verdantacre.model

import com.example.verdantacre.game.BuildingType

sealed interface PlacementSelection {
    data class PlantCrop(val crop: Crop) : PlacementSelection
    data class AddAnimal(val animal: Animal) : PlacementSelection
    data class Build(val buildingType: BuildingType) : PlacementSelection
    object Demolish : PlacementSelection
}
