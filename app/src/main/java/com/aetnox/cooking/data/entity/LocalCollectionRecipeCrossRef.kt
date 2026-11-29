package com.aetnox.cooking.data.entity

import androidx.room.Entity

@Entity(
    tableName = "local_collection_recipe_cross_ref",
    primaryKeys = ["collectionId", "recipeId"]
)
data class LocalCollectionRecipeCrossRef(
    val collectionId: String,
    val recipeId: String,
    val orderIndex: Int = 0
)
