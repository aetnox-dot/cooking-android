package com.aetnox.cooking.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "server_notifications")
data class ServerNotificationEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val body: String,
    val type: String,
    val receivedAt: Long,
    val isRead: Boolean
)
