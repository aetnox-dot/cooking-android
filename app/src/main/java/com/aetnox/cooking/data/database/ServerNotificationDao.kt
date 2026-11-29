package com.aetnox.cooking.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.aetnox.cooking.data.entity.ServerNotificationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ServerNotificationDao {
    @Query("SELECT * FROM server_notifications ORDER BY receivedAt DESC")
    fun getAllNotifications(): Flow<List<ServerNotificationEntity>>

    @Query("SELECT COUNT(*) FROM server_notifications WHERE isRead = 0")
    fun getUnreadCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNotification(notification: ServerNotificationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotification(notification: ServerNotificationEntity)

    @Query("UPDATE server_notifications SET isRead = 1 WHERE id = :id")
    suspend fun markAsRead(id: String)

    @Query("UPDATE server_notifications SET isRead = 1")
    suspend fun markAllAsRead()

    @Query("DELETE FROM server_notifications WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM server_notifications")
    suspend fun deleteAll()

    @Query("SELECT * FROM server_notifications WHERE id = :id LIMIT 1")
    suspend fun getNotificationById(id: String): ServerNotificationEntity?
}
