package com.aetnox.cooking.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "recipes",
    indices = [
        Index(value = ["recipe_id"], unique = true)
    ]
)
data class RecipeEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "recipe_id", defaultValue = "")
    val recipeId: String = generateRecipeId(),
    val title: String,
    @ColumnInfo(defaultValue = "")
    val description: String = "",
    val prepTimeMinutes: Int = 0,
    val cookTimeMinutes: Int = 0,
    val servingsEnabled: Boolean = true,
    val baseServings: Double = 4.0,
    val yieldUnit: String = "порций",
    val status: String = STATUS_PLANNED,
    @ColumnInfo(name = "is_favorite", defaultValue = "0")
    val isFavorite: Boolean = false,
    val rating: Int = 0,
    val postCookNote: String = "",
    val chefHeatingType: String = "",
    val chefTemperature: String = "",
    val chefTiming: String = "",
    val chefReadinessSign: String = "",
    val notes: String = "",
    val rawNotes: String = "",
    val sourceUrl: String = "",
    val imageUrisJson: String = "[]",
    val calories: Double? = null,
    val protein: Double? = null,
    val fat: Double? = null,
    val carbs: Double? = null,
    val cloudId: String? = null,
    val cloudAccessCode: String? = null,
    @ColumnInfo(name = "is_in_cart", defaultValue = "0")
    val isInCart: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "content_hash", defaultValue = "")
    val contentHash: String = "",
    @ColumnInfo(name = "last_synced_hash", defaultValue = "NULL")
    val lastSyncedHash: String? = null
) {
    /**
     * Внутренний локальный идентификатор (localId) для быстрых связей SQLite.
     */
    val localId: Long
        get() = id

    companion object {
        const val STATUS_PLANNED = "PLANNED"         // В планах
        const val STATUS_VERIFIED = "VERIFIED"       // Проверено
        const val STATUS_NEEDS_WORK = "NEEDS_WORK"   // Работа над ошибками
        const val STATUS_ARCHIVED = "ARCHIVED"       // Архив

        fun generateRecipeId(originCloudId: String? = null): String {
            if (!originCloudId.isNullOrBlank()) {
                val clean = originCloudId.trim()
                return if (clean.startsWith("rcp_")) clean else "rcp_$clean"
            }
            return "rcp_" + java.util.UUID.randomUUID().toString().replace("-", "").take(12)
        }
    }
}
