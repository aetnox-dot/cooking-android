package com.aetnox.cooking.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.PrimaryKey

/**
 * Виртуальная таблица FTS для мгновенного полнотекстового поиска рецептов.
 * Индексирует заголовок, ингредиенты, заметки шефа и теги.
 */
@Entity(tableName = "recipes_fts")
@Fts4
data class RecipeFtsEntity(
    @PrimaryKey
    @ColumnInfo(name = "rowid")
    val rowid: Long,
    val recipeId: String,
    val title: String,
    val ingredients: String,
    val chefNotes: String,
    val tags: String
)
