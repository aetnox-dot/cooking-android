package com.aetnox.cooking.data.remote

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.aetnox.cooking.BuildConfig
import com.aetnox.cooking.ui.util.AppLogger
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

data class GoogleSignInAccount(
    val idToken: String,
    val email: String,
    val displayName: String? = null
)

/**
 * Хелпер авторизации через Google Sign-In с использованием Android Credential Manager.
 * Получает Google ID Token (JWT) для эндпоинта `POST /api/v1/auth/google`.
 */
class GoogleAuthHelper(private val context: Context) {

    private fun Context.findActivity(): Activity? {
        var ctx = this
        while (ctx is ContextWrapper) {
            if (ctx is Activity) return ctx
            ctx = ctx.baseContext
        }
        return null
    }

    /**
     * Запрашивает Google Sign-In через Credential Manager UI.
     * Возвращает Result с [GoogleSignInAccount] (idToken, email, displayName).
     */
    suspend fun signInWithGoogle(): Result<GoogleSignInAccount> {
        val activity = context.findActivity()
        if (activity == null) {
            AppLogger.e(TAG, "Ошибка Google Sign-In: Context не является Activity (${context.javaClass.name})")
            return Result.failure(IllegalStateException("Требуется Activity для отображения выбора аккаунта Google"))
        }

        val clientId = getWebClientId()
        if (clientId.isBlank()) {
            AppLogger.e(TAG, "GOOGLE_WEB_CLIENT_ID не настроен")
            return Result.failure(IllegalStateException("GOOGLE_WEB_CLIENT_ID не настроен"))
        }

        AppLogger.i(TAG, "Запуск Google Sign-In через CredentialManager (clientId=${clientId.take(20)}...)")

        val credentialManager = CredentialManager.create(activity)

        return try {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(clientId)
                .setAutoSelectEnabled(false)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val response = credentialManager.getCredential(activity, request)
            val credential = response.credential

            when {
                credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL -> {
                    val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                    AppLogger.i(TAG, "Google Sign-In успешен для email=${googleIdTokenCredential.id}")
                    Result.success(
                        GoogleSignInAccount(
                            idToken = googleIdTokenCredential.idToken,
                            email = googleIdTokenCredential.id,
                            displayName = googleIdTokenCredential.displayName
                        )
                    )
                }
                else -> {
                    AppLogger.e(TAG, "Неподдерживаемый тип учетных данных: ${credential.type}")
                    Result.failure(IllegalStateException("Неподдерживаемый тип учетных данных: ${credential.type}"))
                }
            }
        } catch (e: GetCredentialCancellationException) {
            AppLogger.d(TAG, "Пользователь отменил вход через Google")
            Result.failure(e)
        } catch (e: GetCredentialException) {
            AppLogger.e(TAG, "Ошибка CredentialManager [type=${e.type}]: ${e.message}", e)
            Result.failure(e)
        } catch (e: Exception) {
            AppLogger.e(TAG, "Неожиданная ошибка при входе через Google: ${e.message}", e)
            Result.failure(e)
        }
    }

    companion object {
        private const val TAG = "GoogleAuthHelper"

        /**
         * Web Application OAuth Client ID (audience сервера).
         * Именно он передаётся в `setServerClientId(...)` для получения ID Token для бэкенда.
         */
        const val WEB_CLIENT_ID = "602114875689-81b051g5uv7b7srmsms5j6p54al1uccj.apps.googleusercontent.com"

        // Android OAuth Client IDs (зарегистрированы в консоли Google Cloud с SHA-1 для Android):
        // Debug:   602114875689-mm3ub5pmpuk7k16rspvl4r4pdkb2ffqj.apps.googleusercontent.com
        // Release: 602114875689-7kodg2rk0pv6v5ubdr1j58iloplmlqv7.apps.googleusercontent.com

        fun getWebClientId(): String {
            val buildConfigId = runCatching { BuildConfig.GOOGLE_WEB_CLIENT_ID }.getOrNull()
            if (!buildConfigId.isNullOrBlank()) return buildConfigId
            return WEB_CLIENT_ID
        }
    }
}
