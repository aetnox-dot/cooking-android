package com.aetnox.cooking.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.aetnox.cooking.data.entity.LocalCollectionEntity
import com.aetnox.cooking.data.entity.LocalCollectionRecipeCrossRef
import kotlinx.coroutines.flow.Flow

@Dao
interface LocalCollectionDao {

    @Query("SELECT * FROM local_collections ORDER BY updatedAt DESC")
    fun getAllCollections(): Flow<List<LocalCollectionEntity>>

    @Query("SELECT * FROM local_collections ORDER BY updatedAt DESC")
    suspend fun getAllCollectionsSync(): List<LocalCollectionEntity>

    @Query("SELECT * FROM local_collection_recipe_cross_ref")
    fun getAllCrossRefs(): Flow<List<LocalCollectionRecipeCrossRef>>

    @Query("SELECT * FROM local_collections WHERE collectionId = :id LIMIT 1")
    suspend fun getCollectionById(id: String): LocalCollectionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCollection(collection: LocalCollectionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCrossRefs(refs: List<LocalCollectionRecipeCrossRef>)

    @Query("DELETE FROM local_collection_recipe_cross_ref WHERE collectionId = :collectionId")
    suspend fun deleteCrossRefsForCollection(collectionId: String)

    @Query("DELETE FROM local_collections WHERE collectionId = :collectionId")
    suspend fun deleteCollectionOnly(collectionId: String)

    @Transaction
    suspend fun deleteCollection(collectionId: String) {
        deleteCrossRefsForCollection(collectionId)
        deleteCollectionOnly(collectionId)
    }

    @Query("SELECT recipeId FROM local_collection_recipe_cross_ref WHERE collectionId = :collectionId ORDER BY orderIndex ASC")
    suspend fun getRecipeIdsForCollection(collectionId: String): List<String>

    @Transaction
    suspend fun saveCollectionWithRecipes(
        collection: LocalCollectionEntity,
        recipeIds: List<String>
    ) {
        insertCollection(collection)
        deleteCrossRefsForCollection(collection.collectionId)
        val refs = recipeIds.mapIndexed { index, rId ->
            LocalCollectionRecipeCrossRef(
                collectionId = collection.collectionId,
                recipeId = rId,
                orderIndex = index
            )
        }
        if (refs.isNotEmpty()) {
            insertCrossRefs(refs)
        }
    }
}
