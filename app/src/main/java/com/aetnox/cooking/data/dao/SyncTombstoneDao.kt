package com.aetnox.cooking.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.aetnox.cooking.data.entity.SyncTombstoneEntity

@Dao
interface SyncTombstoneDao {
    @Query("SELECT * FROM sync_tombstones")
    suspend fun getAllTombstonesSync(): List<SyncTombstoneEntity>

    @Query("SELECT * FROM sync_tombstones WHERE recipe_id = :recipeId")
    suspend fun getTombstoneByRecipeId(recipeId: String): SyncTombstoneEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTombstone(tombstone: SyncTombstoneEntity)

    @Query("DELETE FROM sync_tombstones WHERE recipe_id = :recipeId")
    suspend fun deleteTombstone(recipeId: String)
}
