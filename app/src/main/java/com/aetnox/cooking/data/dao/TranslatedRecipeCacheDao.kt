package com.aetnox.cooking.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.aetnox.cooking.data.entity.TranslatedRecipeCacheEntity

@Dao
interface TranslatedRecipeCacheDao {

    @Query(
        """
        SELECT * FROM translated_recipes_cache
        WHERE recipe_id = :recipeId AND target_lang = :targetLang AND content_hash = :contentHash
        LIMIT 1
        """
    )
    suspend fun getCachedTranslation(
        recipeId: String,
        targetLang: String,
        contentHash: String
    ): TranslatedRecipeCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTranslation(entry: TranslatedRecipeCacheEntity)

    @Query("DELETE FROM translated_recipes_cache WHERE recipe_id = :recipeId")
    suspend fun deleteByRecipeId(recipeId: String)

    @Query("DELETE FROM translated_recipes_cache")
    suspend fun clearAll()
}
