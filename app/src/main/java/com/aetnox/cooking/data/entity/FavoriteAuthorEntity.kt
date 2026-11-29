package com.aetnox.cooking.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Локальное хранение избранных авторов без серверных подписок.
 */
@Entity(tableName = "favorite_authors")
data class FavoriteAuthorEntity(
    @PrimaryKey
    val authorSlug: String,
    val displayName: String = "",
    val addedAt: Long = System.currentTimeMillis(),
    val lastCheckedAt: Long = System.currentTimeMillis()
)
