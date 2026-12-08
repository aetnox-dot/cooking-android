package com.aetnox.cooking.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index

@Entity(
    tableName = "translated_recipes_cache",
    primaryKeys = ["recipe_id", "target_lang", "content_hash"],
    indices = [
        Index(value = ["recipe_id"]),
        Index(value = ["created_at"])
    ]
)
data class TranslatedRecipeCacheEntity(
    @ColumnInfo(name = "recipe_id")
    val recipeId: String,
    @ColumnInfo(name = "target_lang")
    val targetLang: String,
    @ColumnInfo(name = "content_hash")
    val contentHash: String,
    @ColumnInfo(name = "translated_payload_json")
    val translatedPayloadJson: String,
    @ColumnInfo(name = "source_provider")
    val sourceProvider: String = "server",
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)
