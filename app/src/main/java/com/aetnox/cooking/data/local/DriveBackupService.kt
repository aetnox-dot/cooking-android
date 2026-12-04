package com.aetnox.cooking.data.local

import android.content.Context
import com.aetnox.cooking.data.remote.drive.DriveFileItem
import com.aetnox.cooking.data.remote.drive.DriveStorageQuotaExceededException
import com.aetnox.cooking.data.remote.drive.GoogleDriveManager
import java.io.File

enum class QuotaScenario {
    NONE,
    SCENARIO_A, // Лимит Cookin под бэкапы превышен, но место на Диске есть
    SCENARIO_B, // Архив больше всего выделенного лимита, старых копий нет
    SCENARIO_C  // Ошибка storageQuotaExceeded от Google Drive API
}

data class QuotaAlert(
    val scenario: QuotaScenario,
    val messageRu: String,
    val messageEn: String,
    val currentUsageMb: Int = 0,
    val maxLimitMb: Int = 0,
    val archiveSizeMb: Int = 0
)

class QuotaException(val alert: QuotaAlert) : Exception(alert.messageRu)

object DriveBackupService {

    /**
     * Получить список бэкапов на Google Диске (строго игнорируя файлы синхронизации).
     */
    suspend fun getDriveBackups(context: Context): Result<List<DriveFileItem>> {
        val listResult = GoogleDriveManager.listFiles(context)
        return listResult.map { files ->
            files.filter { file ->
                // Строго игнорируем любые файлы синхронизации (sync/, sync_*, sync_media_*)
                !file.name.startsWith("sync/") &&
                !file.name.startsWith("sync_") &&
                !file.name.contains("sync_index") &&
                !file.name.contains("settings.json.gz") &&
                (file.name.endsWith(".zip") || file.appProperties["isBackup"] == "true")
            }.sortedByDescending { it.modifiedTime }
        }
    }

    /**
     * Загрузка бэкапа на Google Drive с авто-ротацией и разделением 3 сценариев ошибок.
     */
    suspend fun uploadBackupToDrive(
        context: Context,
        backupFile: File,
        backupName: String,
        preset: MediaBackupPreset,
        autoRotate: Boolean = true,
        onProgress: ((Float, String) -> Unit)? = null
    ): Result<DriveFileItem> {
        val settings = AppSettingsManager.getSettings(context)
        val maxStorageBytes = settings.maxBackupStorageMb.toLong() * 1024L * 1024L
        val archiveSize = backupFile.length()

        // Сценарий Б: архив больше всего выделенного лимита
        if (archiveSize > maxStorageBytes) {
            val sizeMb = (archiveSize / (1024 * 1024)).toInt().coerceAtLeast(1)
            return Result.failure(
                QuotaException(
                    QuotaAlert(
                        scenario = QuotaScenario.SCENARIO_B,
                        messageRu = "Размер архива ($sizeMb МБ) превышает установленный лимит (${settings.maxBackupStorageMb} МБ). Увеличьте лимит, уменьшите качество медиа или отключите фото.",
                        messageEn = "Archive size ($sizeMb MB) exceeds the set limit (${settings.maxBackupStorageMb} MB). Increase the limit, reduce media quality, or disable photos.",
                        archiveSizeMb = sizeMb,
                        maxLimitMb = settings.maxBackupStorageMb
                    )
                )
            )
        }

        // Проверяем существующие бэкапы
        val existingBackupsRes = getDriveBackups(context)
        if (existingBackupsRes.isFailure) {
            return Result.failure(existingBackupsRes.exceptionOrNull()!!)
        }

        val existing = existingBackupsRes.getOrDefault(emptyList()).toMutableList()
        var currentTotalBytes = existing.sumOf { it.sizeBytes }

        // Если суммарный вес + новый архив превышает лимит
        if (currentTotalBytes + archiveSize > maxStorageBytes) {
            if (autoRotate && existing.isNotEmpty()) {
                // Авто-ротация: удаляем самые старые бэкапы (отсортированные по возрастанию даты)
                val sortedOldestFirst = existing.sortedBy { it.modifiedTime }
                for (oldBackup in sortedOldestFirst) {
                    if (currentTotalBytes + archiveSize <= maxStorageBytes) break
                    onProgress?.invoke(0.1f, "Освобождение места: удаление старой копии...")
                    val delRes = GoogleDriveManager.deleteFile(context, oldBackup.id)
                    // Счётчик уменьшаем только при фактическом удалении — иначе
                    // при ошибке API архив уйдёт в переполненное хранилище
                    if (delRes.isSuccess) {
                        currentTotalBytes -= oldBackup.sizeBytes
                    }
                }
            } else if (existing.isNotEmpty()) {
                // Сценарий А: лимит превышен, требуется решение пользователя
                val usageMb = (currentTotalBytes / (1024 * 1024)).toInt()
                return Result.failure(
                    QuotaException(
                        QuotaAlert(
                            scenario = QuotaScenario.SCENARIO_A,
                            messageRu = "Превышен лимит места под бэкапы Cookin ($usageMb из ${settings.maxBackupStorageMb} МБ). Увеличьте лимит или удалите старые копии.",
                            messageEn = "Cookin backup storage limit reached ($usageMb of ${settings.maxBackupStorageMb} MB). Increase the limit or remove older backups.",
                            currentUsageMb = usageMb,
                            maxLimitMb = settings.maxBackupStorageMb
                        )
                    )
                )
            }
        }

        // Загрузка файла на Google Диск
        onProgress?.invoke(0.3f, "Загрузка на Google Диск...")
        val bytes = backupFile.readBytes()
        val cleanFileName = "backup_${System.currentTimeMillis()}.zip"
        val appProps = mapOf(
            "isBackup" to "true",
            "backupName" to backupName,
            "mediaPreset" to preset.name,
            "sizeBytes" to archiveSize.toString()
        )
        val uploadRes = GoogleDriveManager.uploadFile(
            context = context,
            name = cleanFileName,
            mimeType = "application/zip",
            bytes = bytes,
            appProperties = appProps
        )
        // Сценарий В: закончилось место на самом Google Диске.
        // ВАЖНО: uploadFile НЕ пробрасывает исключение, а заворачивает его в Result.failure —
        // поэтому детектим квоту по типу исключения внутри Result, а не через try/catch.
        val quotaErr = uploadRes.exceptionOrNull() as? DriveStorageQuotaExceededException
        if (quotaErr != null) {
            return Result.failure(
                QuotaException(
                    QuotaAlert(
                        scenario = QuotaScenario.SCENARIO_C,
                        messageRu = "Недостаточно места на вашем Google Диске. Освободите место на Диске или удалите файлы синхронизации приложения.",
                        messageEn = "Insufficient storage space on your Google Drive. Free up space on Drive or clear app sync data."
                    )
                )
            )
        }
        onProgress?.invoke(1.0f, "Загрузка завершена!")
        return uploadRes
    }
}
