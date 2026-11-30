package com.aetnox.cooking.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "ingredients",
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("recipeId")]
)
data class IngredientEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val recipeId: Long,
    @ColumnInfo(defaultValue = "0")
    val refId: Int = 0,
    val name: String,
    val amount: Double = 0.0,
    val unit: String = "г",
    val selectedUnit: String = unit,
    val gramsPerUnit: Double? = null,
    val note: String = "",
    val groupName: String = "",
    val orderIndex: Int = 0
)
