package com.aetnox.cooking.data.remote.drive

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class DriveFileItem(
    val id: String,
    val name: String,
    val sizeBytes: Long = 0L,
    val modifiedTime: String = "",
    val appProperties: Map<String, String> = emptyMap()
)

class DriveStorageQuotaExceededException(message: String) : IOException(message)
class DriveAuthExpiredException(message: String = "Google Drive authorization expired") : IOException(message)

/**
 * Менеджер взаимодействия с Google Drive API v3 исключительно в пространстве appDataFolder.
 */
object GoogleDriveManager {
    const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"
    private const val PREFS_NAME = "google_drive_prefs"
    private const val KEY_DRIVE_TOKEN = "drive_access_token"
    private const val KEY_DRIVE_TOKEN_TIME = "drive_token_timestamp"

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    fun isDriveAuthorized(context: Context): Boolean {
        val token = getSavedAccessToken(context)
        return !token.isNullOrBlank()
    }

    fun getSavedAccessToken(context: Context): String? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_DRIVE_TOKEN, null)
        val token = com.aetnox.cooking.data.remote.SecureTokenCipher.decrypt(raw)
        val time = prefs.getLong(KEY_DRIVE_TOKEN_TIME, 0L)
        // Токены живут около 1 часа (3600 с), держим окно валидности 50 минут
        if (token.isNullOrBlank() || System.currentTimeMillis() - time > 50 * 60 * 1000L) {
            return null
        }
        return token
    }

    fun saveAccessToken(context: Context, token: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DRIVE_TOKEN, com.aetnox.cooking.data.remote.SecureTokenCipher.encrypt(token))
            .putLong(KEY_DRIVE_TOKEN_TIME, System.currentTimeMillis())
            .apply()
    }

    fun clearAccessToken(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_DRIVE_TOKEN)
            .remove(KEY_DRIVE_TOKEN_TIME)
            .apply()
    }

    /**
     * Инкрементальный запрос доступа к Google Диску (appDataFolder).
     */
    fun requestDriveAccess(
        activity: Activity,
        onSuccess: (accessToken: String) -> Unit,
        onResolutionRequired: (PendingIntent) -> Unit,
        onError: (Throwable) -> Unit
    ) {
        val authorizationRequest = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(DRIVE_APPDATA_SCOPE)))
            .build()

        Identity.getAuthorizationClient(activity)
            .authorize(authorizationRequest)
            .addOnSuccessListener { result ->
                if (result.hasResolution()) {
                    val pendingIntent = result.pendingIntent
                    if (pendingIntent != null) {
                        onResolutionRequired(pendingIntent)
                    } else {
                        onError(IllegalStateException("No pending resolution intent"))
                    }
                } else {
                    val token = result.accessToken
                    if (!token.isNullOrBlank()) {
                        saveAccessToken(activity, token)
                        onSuccess(token)
                    } else {
                        onError(IllegalStateException("Empty Drive access token"))
                    }
                }
            }
            .addOnFailureListener { e -> onError(e) }
    }

    /**
     * Список всех файлов в appDataFolder с фильтрацией и пагинацией.
     */
    suspend fun listFiles(
        context: Context,
        query: String? = null
    ): Result<List<DriveFileItem>> = withContext(Dispatchers.IO) {
        val token = getSavedAccessToken(context)
            ?: return@withContext Result.failure(IllegalStateException("Drive access token is expired or missing"))

        try {
            val list = mutableListOf<DriveFileItem>()
            var pageToken: String? = null

            do {
                var url = "https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&pageSize=100&fields=nextPageToken,files(id,name,size,modifiedTime,appProperties)"
                if (!query.isNullOrBlank()) {
                    url += "&q=" + java.net.URLEncoder.encode(query, "UTF-8")
                }
                if (!pageToken.isNullOrBlank()) {
                    url += "&pageToken=" + java.net.URLEncoder.encode(pageToken, "UTF-8")
                }

                val request = Request.Builder()
                    .url(url)
                    .header("Authorization", "Bearer $token")
                    .get()
                    .build()

                val response = httpClient.newCall(request).execute()
                val bodyString = response.body?.string().orEmpty()

                if (!response.isSuccessful) {
                    if (response.code == 401) {
                        clearAccessToken(context)
                        return@withContext Result.failure(DriveAuthExpiredException())
                    }
                    if (response.code == 403 && bodyString.contains("storageQuotaExceeded")) {
                        throw DriveStorageQuotaExceededException("Google Drive storage quota exceeded")
                    }
                    return@withContext Result.failure(IOException("Drive listFiles failed (${response.code}): $bodyString"))
                }

                val json = JSONObject(bodyString)
                val filesArray = json.optJSONArray("files") ?: JSONArray()

                for (i in 0 until filesArray.length()) {
                    val obj = filesArray.getJSONObject(i)
                    val appProps = mutableMapOf<String, String>()
                    val appPropsObj = obj.optJSONObject("appProperties")
                    if (appPropsObj != null) {
                        for (k in appPropsObj.keys()) {
                            appProps[k] = appPropsObj.optString(k)
                        }
                    }
                    list.add(
                        DriveFileItem(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            sizeBytes = obj.optLong("size", 0L),
                            modifiedTime = obj.optString("modifiedTime", ""),
                            appProperties = appProps
                        )
                    )
                }

                pageToken = json.optString("nextPageToken", "").takeIf { it.isNotBlank() }
            } while (pageToken != null)

            Result.success(list)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Загрузка файла в appDataFolder.
     */
    suspend fun uploadFile(
        context: Context,
        name: String,
        mimeType: String,
        bytes: ByteArray,
        appProperties: Map<String, String> = emptyMap()
    ): Result<DriveFileItem> = withContext(Dispatchers.IO) {
        val token = getSavedAccessToken(context)
            ?: return@withContext Result.failure(IllegalStateException("Drive access token is expired or missing"))

        try {
            val metadataJson = JSONObject().apply {
                put("name", name)
                put("parents", JSONArray().put("appDataFolder"))
                if (appProperties.isNotEmpty()) {
                    val propsObj = JSONObject()
                    appProperties.forEach { (k, v) -> propsObj.put(k, v) }
                    put("appProperties", propsObj)
                }
            }

            val multipartBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart(
                    "metadata",
                    null,
                    metadataJson.toString().toRequestBody("application/json; charset=UTF-8".toMediaType())
                )
                .addFormDataPart(
                    "file",
                    name,
                    bytes.toRequestBody(mimeType.toMediaType())
                )
                .build()

            val request = Request.Builder()
                .url("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,name,size,modifiedTime,appProperties")
                .header("Authorization", "Bearer $token")
                .post(multipartBody)
                .build()

            val response = httpClient.newCall(request).execute()
            val bodyString = response.body?.string().orEmpty()

            if (!response.isSuccessful) {
                if (response.code == 401) {
                    clearAccessToken(context)
                }
                if (response.code == 403 && bodyString.contains("storageQuotaExceeded")) {
                    throw DriveStorageQuotaExceededException("Google Drive storage quota exceeded")
                }
                return@withContext Result.failure(IOException("Drive upload failed (${response.code}): $bodyString"))
            }

            val obj = JSONObject(bodyString)
            Result.success(
                DriveFileItem(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    sizeBytes = obj.optLong("size", bytes.size.toLong()),
                    modifiedTime = obj.optString("modifiedTime", ""),
                    appProperties = appProperties
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Скачивание файла из Google Drive по fileId.
     */
    suspend fun downloadFile(
        context: Context,
        fileId: String
    ): Result<ByteArray> = withContext(Dispatchers.IO) {
        val token = getSavedAccessToken(context)
            ?: return@withContext Result.failure(IllegalStateException("Drive access token is expired or missing"))

        try {
            val request = Request.Builder()
                .url("https://www.googleapis.com/drive/v3/files/$fileId?alt=media")
                .header("Authorization", "Bearer $token")
                .get()
                .build()

            val response = httpClient.newCall(request).execute()
            if (!response.isSuccessful) {
                if (response.code == 401) {
                    clearAccessToken(context)
                }
                val body = response.body?.string().orEmpty()
                return@withContext Result.failure(IOException("Drive download failed (${response.code}): $body"))
            }

            val bytes = response.body?.bytes() ?: ByteArray(0)
            Result.success(bytes)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Удаление файла из Google Drive по fileId.
     */
    suspend fun deleteFile(
        context: Context,
        fileId: String
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val token = getSavedAccessToken(context)
            ?: return@withContext Result.failure(IllegalStateException("Drive access token is expired or missing"))

        try {
            val request = Request.Builder()
                .url("https://www.googleapis.com/drive/v3/files/$fileId")
                .header("Authorization", "Bearer $token")
                .delete()
                .build()

            val response = httpClient.newCall(request).execute()
            if (response.isSuccessful || response.code == 404) {
                Result.success(true)
            } else {
                if (response.code == 401) {
                    clearAccessToken(context)
                }
                val body = response.body?.string().orEmpty()
                Result.failure(IOException("Drive delete failed (${response.code}): $body"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
