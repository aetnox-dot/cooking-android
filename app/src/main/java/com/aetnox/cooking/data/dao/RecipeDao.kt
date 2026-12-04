package com.aetnox.cooking.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.aetnox.cooking.data.entity.IngredientEntity
import com.aetnox.cooking.data.entity.RecipeEntity
import com.aetnox.cooking.data.entity.RecipeTagCrossRef
import com.aetnox.cooking.data.entity.StepEntity
import com.aetnox.cooking.data.entity.TagEntity
import com.aetnox.cooking.data.relation.RecipeWithDetails
import kotlinx.coroutines.flow.Flow

@Dao
interface RecipeDao {

    @Transaction
    @Query("SELECT * FROM recipes ORDER BY updatedAt DESC")
    fun getAllRecipesWithDetails(): Flow<List<RecipeWithDetails>>

    @Transaction
    @Query("SELECT * FROM recipes WHERE id = :id")
    fun getRecipeWithDetailsById(id: Long): Flow<RecipeWithDetails?>

    @Transaction
    @Query("SELECT * FROM recipes WHERE id = :id")
    suspend fun getRecipeWithDetailsByIdSync(id: Long): RecipeWithDetails?

    @Transaction
    @Query("SELECT * FROM recipes WHERE recipe_id = :recipeId LIMIT 1")
    suspend fun getRecipeWithDetailsByGlobalIdSync(recipeId: String): RecipeWithDetails?

    @Transaction
    @Query("SELECT * FROM recipes WHERE cloudId = :cloudId LIMIT 1")
    suspend fun getRecipeWithDetailsByCloudIdSync(cloudId: String): RecipeWithDetails?

    @Transaction
    @Query("SELECT * FROM recipes WHERE recipe_id = :recipeId LIMIT 1")
    fun getRecipeWithDetailsByGlobalId(recipeId: String): Flow<RecipeWithDetails?>

    @Transaction
    @Query("""
        SELECT recipes.* FROM recipes
        JOIN recipes_fts ON recipes.id = recipes_fts.rowid
        WHERE recipes_fts MATCH :ftsQuery
        ORDER BY recipes.updatedAt DESC
    """)
    fun searchRecipesFts(ftsQuery: String): Flow<List<RecipeWithDetails>>

    @Transaction
    @Query("""
        SELECT recipes.* FROM recipes
        JOIN recipes_fts ON recipes.id = recipes_fts.rowid
        WHERE recipes_fts MATCH :ftsQuery
        ORDER BY recipes.updatedAt DESC
    """)
    suspend fun searchRecipesFtsSync(ftsQuery: String): List<RecipeWithDetails>

    @Transaction
    @Query("SELECT * FROM recipes ORDER BY updatedAt DESC")
    suspend fun getAllRecipesWithDetailsSync(): List<RecipeWithDetails>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecipe(recipe: RecipeEntity): Long

    @Update
    suspend fun updateRecipe(recipe: RecipeEntity)

    @Delete
    suspend fun deleteRecipe(recipe: RecipeEntity)

    @Query("DELETE FROM recipes WHERE id = :id")
    suspend fun deleteRecipeById(id: Long)

    @Transaction
    suspend fun deleteRecipeWithFts(id: Long) {
        deleteFts(id)
        deleteIngredientsForRecipe(id)
        deleteStepsForRecipe(id)
        deleteRecipeTagCrossRefs(id)
        deleteRecipeById(id)
    }

    @Query("INSERT OR REPLACE INTO recipes_fts (rowid, recipeId, title, ingredients, chefNotes, tags) VALUES (:rowid, :recipeId, :title, :ingredients, :chefNotes, :tags)")
    suspend fun insertOrUpdateFts(rowid: Long, recipeId: String, title: String, ingredients: String, chefNotes: String, tags: String)

    @Query("DELETE FROM recipes_fts WHERE rowid = :rowid")
    suspend fun deleteFts(rowid: Long)

    @Query("DELETE FROM recipes_fts")
    suspend fun deleteAllFts()

    @Query("UPDATE recipes SET is_favorite = :isFavorite, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateFavoriteStatus(id: Long, isFavorite: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE recipes SET is_in_cart = :isInCart, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateCartStatus(id: Long, isInCart: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE recipes SET is_in_cart = 0, updatedAt = :updatedAt WHERE is_in_cart = 1")
    suspend fun clearAllCartRecipes(updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE recipes SET cloudId = :cloudId, cloudAccessCode = :cloudAccessCode WHERE id = :id")
    suspend fun updateCloudInfo(id: Long, cloudId: String?, cloudAccessCode: String?)

    @Query("UPDATE recipes SET last_synced_hash = :hash WHERE id = :id")
    suspend fun updateLastSyncedHash(id: Long, hash: String?)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIngredients(ingredients: List<IngredientEntity>)

    @Query("DELETE FROM ingredients WHERE recipeId = :recipeId")
    suspend fun deleteIngredientsForRecipe(recipeId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSteps(steps: List<StepEntity>)

    @androidx.room.Update
    suspend fun updateStep(step: StepEntity)

    @Query("SELECT * FROM steps")
    suspend fun getAllSteps(): List<StepEntity>

    @Query("UPDATE recipes SET updatedAt = :updatedAt, content_hash = :contentHash WHERE id = :id")
    suspend fun updateRecipeTimestampAndHash(id: Long, updatedAt: Long, contentHash: String)

    @Query("DELETE FROM steps WHERE recipeId = :recipeId")
    suspend fun deleteStepsForRecipe(recipeId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTag(tag: TagEntity): Long

    @Query("SELECT * FROM tags WHERE name = :name LIMIT 1")
    suspend fun getTagByName(name: String): TagEntity?

    @Query("SELECT * FROM tags ORDER BY name ASC")
    fun getAllTags(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags ORDER BY name ASC")
    suspend fun getAllTagsSync(): List<TagEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecipeTagCrossRef(crossRef: RecipeTagCrossRef)

    @Query("DELETE FROM recipe_tag_cross_ref WHERE recipeId = :recipeId")
    suspend fun deleteRecipeTagCrossRefs(recipeId: Long)

    @Transaction
    suspend fun saveFullRecipe(
        recipe: RecipeEntity,
        ingredients: List<IngredientEntity>,
        steps: List<StepEntity>,
        tags: List<String>,
        preserveUpdatedAt: Boolean = false
    ): Long {
        val now = System.currentTimeMillis()
        val rcpId = if (recipe.recipeId.isNotBlank()) recipe.recipeId else RecipeEntity.generateRecipeId(recipe.cloudId)
        val computedHash = com.aetnox.cooking.data.entity.RecipeContentHasher.computeHash(
            title = recipe.title,
            baseServings = recipe.baseServings,
            yieldUnit = recipe.yieldUnit,
            ingredients = ingredients,
            steps = steps,
            notes = recipe.notes,
            chefNotes = "${recipe.chefHeatingType} ${recipe.chefTemperature} ${recipe.chefTiming} ${recipe.chefReadinessSign} ${recipe.postCookNote}",
            description = recipe.description
        )

        val finalUpdatedAt = if (preserveUpdatedAt && recipe.updatedAt > 0L) recipe.updatedAt else now

        val recipeToSave = recipe.copy(
            recipeId = rcpId,
            updatedAt = finalUpdatedAt,
            contentHash = computedHash
        )

        val localId = if (recipeToSave.id == 0L) {
            val existingId = getRecipeWithDetailsByGlobalIdSync(rcpId)?.recipe?.id
            if (existingId != null && existingId > 0L) {
                updateRecipe(recipeToSave.copy(id = existingId))
                existingId
            } else {
                insertRecipe(recipeToSave)
            }
        } else {
            updateRecipe(recipeToSave)
            recipeToSave.id
        }

        // Update ingredients (preserve existing positive refIds, assign sequential refIds to new/unset ones)
        deleteIngredientsForRecipe(localId)
        var nextRefId = (ingredients.maxOfOrNull { it.refId } ?: 0).coerceAtLeast(0)
        val prepIngredients = ingredients.mapIndexed { index, ing ->
            val assignedRefId = if (ing.refId > 0) ing.refId else ++nextRefId
            ing.copy(recipeId = localId, refId = assignedRefId, orderIndex = index)
        }
        insertIngredients(prepIngredients)

        // Update steps
        deleteStepsForRecipe(localId)
        val prepSteps = steps.mapIndexed { index, step ->
            step.copy(recipeId = localId, stepNumber = index + 1)
        }
        insertSteps(prepSteps)

        // Update tags
        deleteRecipeTagCrossRefs(localId)
        for (tagName in tags.map { it.trim() }.filter { it.isNotEmpty() }) {
            var tag = getTagByName(tagName)
            if (tag == null) {
                val tagId = insertTag(TagEntity(name = tagName))
                tag = TagEntity(id = tagId, name = tagName)
            }
            if (tag.id > 0) {
                insertRecipeTagCrossRef(RecipeTagCrossRef(recipeId = localId, tagId = tag.id))
            }
        }

        // Update FTS Index
        val ingText = ingredients.joinToString(" ") { it.name }
        val chefText = listOf(recipe.chefHeatingType, recipe.chefTemperature, recipe.chefTiming, recipe.chefReadinessSign, recipe.notes, recipe.postCookNote, recipe.rawNotes)
            .filter { it.isNotBlank() }
            .joinToString(" ")
        val tagsText = tags.joinToString(" ")

        insertOrUpdateFts(
            rowid = localId,
            recipeId = rcpId,
            title = recipe.title,
            ingredients = ingText,
            chefNotes = chefText,
            tags = tagsText
        )

        return localId
    }

    @Transaction
    suspend fun clearAllData() {
        deleteAllFts()
        deleteIngredientsAll()
        deleteStepsAll()
        deleteRecipeTagCrossRefsAll()
        deleteRecipesAll()
    }

    @Transaction
    suspend fun replaceAllData(items: List<RecipeWithDetails>) {
        clearAllDataIncludingTags()
        for (item in items) {
            saveFullRecipe(
                recipe = item.recipe,
                ingredients = item.ingredients,
                steps = item.steps,
                tags = item.tags.map { it.name }
            )
        }
    }

    @Transaction
    suspend fun clearAllDataIncludingTags() {
        deleteAllFts()
        deleteIngredientsAll()
        deleteStepsAll()
        deleteRecipeTagCrossRefsAll()
        deleteRecipesAll()
        deleteTagsAll()
        // «Полная замена базы» обязана чистить и социальные таблицы — иначе после
        // восстановления бэкапа остаются старые подборки с висячими ссылками
        // на удалённые рецепты и дубли избранных авторов
        deleteLocalCollectionCrossRefsAll()
        deleteLocalCollectionsAll()
        deleteFavoriteAuthorsAll()
    }
    @Query("DELETE FROM tags")
    suspend fun deleteTagsAll()

    @Query("DELETE FROM local_collections")
    suspend fun deleteLocalCollectionsAll()

    @Query("DELETE FROM local_collection_recipe_cross_ref")
    suspend fun deleteLocalCollectionCrossRefsAll()

    @Query("DELETE FROM favorite_authors")
    suspend fun deleteFavoriteAuthorsAll()

    @Query("DELETE FROM ingredients")
    suspend fun deleteIngredientsAll()

    @Query("DELETE FROM steps")
    suspend fun deleteStepsAll()

    @Query("DELETE FROM recipe_tag_cross_ref")
    suspend fun deleteRecipeTagCrossRefsAll()

    @Query("DELETE FROM recipes")
    suspend fun deleteRecipesAll()
}
