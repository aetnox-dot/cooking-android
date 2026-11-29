package com.aetnox.cooking.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.aetnox.cooking.data.entity.FavoriteAuthorEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteAuthorDao {

    @Query("SELECT * FROM favorite_authors ORDER BY addedAt DESC")
    fun getAllFavoriteAuthors(): Flow<List<FavoriteAuthorEntity>>

    @Query("SELECT * FROM favorite_authors ORDER BY addedAt DESC")
    suspend fun getAllFavoriteAuthorsSync(): List<FavoriteAuthorEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_authors WHERE authorSlug = :authorSlug)")
    fun isAuthorFavorite(authorSlug: String): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_authors WHERE authorSlug = :authorSlug)")
    suspend fun isAuthorFavoriteSync(authorSlug: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavoriteAuthor(author: FavoriteAuthorEntity)

    @Query("DELETE FROM favorite_authors WHERE authorSlug = :authorSlug")
    suspend fun deleteFavoriteAuthor(authorSlug: String)

    @Query("UPDATE favorite_authors SET lastCheckedAt = :timestamp WHERE authorSlug = :authorSlug")
    suspend fun updateLastChecked(authorSlug: String, timestamp: Long = System.currentTimeMillis())
}
