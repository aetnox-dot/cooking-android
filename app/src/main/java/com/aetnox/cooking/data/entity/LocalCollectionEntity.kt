package com.aetnox.cooking.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "local_collections")
data class LocalCollectionEntity(
    @PrimaryKey
    val collectionId: String = generateCollectionId(),
    val title: String,
    val description: String = "",
    val coverUri: String? = null,
    val isCloud: Boolean = false,
    val slug: String = "",
    val isPublic: Boolean = true,
    val accessCode: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    companion object {
        fun generateCollectionId(): String {
            return "col_" + UUID.randomUUID().toString().replace("-", "").take(12)
        }
    }
}
