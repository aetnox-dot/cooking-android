package com.aetnox.cooking.data.remote

import android.content.Context
import com.aetnox.cooking.BuildConfig
import com.aetnox.cooking.domain.net.AppOkHttp
import com.aetnox.cooking.domain.net.ExperimentalSettingsManager
import com.aetnox.cooking.ui.util.AppLocaleManager
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import java.io.IOException

/**
 * Сборка сетевого стека Cooking Backend (документация, раздел 7):
 *  - VersionBlockInterceptor: блокирует сетевые вызовы при устаревшей версии (кроме /app/config);
 *  - AuthInterceptor: Bearer-токен на все запросы, кроме публичных путей;
 *  - VersionInterceptor: X-App-Version на каждый запрос.
 */
object BackendClient {

    const val BASE_URL = "https://cooking.aetnox.workers.dev/api/v1/"

    val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    /** Пути, которым не нужен Bearer-токен. */
    private val PUBLIC_PATHS = setOf("app/config", "auth/google")
    
    @Volatile
    var isNetworkBlockedByVersion = false

    private fun isPublic(request: Request): Boolean {
        val path = request.url.encodedPath.removePrefix("/api/v1/")
        return path in PUBLIC_PATHS
    }

    class AuthInterceptor(private val appContext: Context) : Interceptor {
        override fun intercept(chain: Interceptor.Chain): Response {
            val request = chain.request()
            if (isPublic(request)) return chain.proceed(request)

            val token = SessionManager.getTokenBlocking(appContext)
                ?: return chain.proceed(request)

            return chain.proceed(
                request.newBuilder()
                    .header("Authorization", "Bearer $token")
                    .build()
            )
        }
    }

    class VersionBlockInterceptor : Interceptor {
        override fun intercept(chain: Interceptor.Chain): Response {
            val request = chain.request()
            val path = request.url.encodedPath.removePrefix("/api/v1/")
            if (isNetworkBlockedByVersion && path != "app/config") {
                throw IOException("App version is outdated. Network requests are blocked.")
            }
            return chain.proceed(request)
        }
    }

    class VersionInterceptor : Interceptor {
        override fun intercept(chain: Interceptor.Chain): Response {
            return chain.proceed(
                chain.request().newBuilder()
                    .header("X-App-Version", BuildConfig.VERSION_CODE.toString())
                    .header("X-App-Lang", if (AppLocaleManager.isEnglish) "en" else "ru")
                    .header("Content-Type", "application/json")
                    .build()
            )
        }
    }

    /**
     * Компактное логирование сетевых запросов и ответов в Logcat (тег CookingNetwork).
     */
    class DetailedLoggingInterceptor : Interceptor {
        override fun intercept(chain: Interceptor.Chain): Response {
            val request = chain.request()
            val startTime = System.currentTimeMillis()

            val reqMsg = StringBuilder()
            reqMsg.append("▶️ [REQUEST] ${request.method} ${request.url}")

            // Тела auth-запросов/ответов не логируем: там Google id_token и сессионный токен
            val isAuthCall = request.url.encodedPath.contains("/auth/")

            val reqBody = request.body
            if (reqBody != null) {
                if (isAuthCall) {
                    reqMsg.append("\nPayload: [скрыт: auth]")
                } else {
                    try {
                        val buffer = okio.Buffer()
                        reqBody.writeTo(buffer)
                        val bodyString = buffer.readUtf8()
                        val truncatedBody = if (bodyString.length > 800) bodyString.take(800) + "... [всего ${bodyString.length} симв.]" else bodyString
                        reqMsg.append("\nPayload: ").append(truncatedBody)
                    } catch (e: Exception) {
                        reqMsg.append("\nPayload: [Ошибка чтения тела запроса: ${e.message}]")
                    }
                }
            }
            android.util.Log.d("CookingNetwork", reqMsg.toString())

            return try {
                val response = chain.proceed(request)
                val duration = System.currentTimeMillis() - startTime

                val respMsg = StringBuilder()
                respMsg.append("◀️ [RESPONSE ${response.code}] ${request.method} ${request.url} (${duration} ms)")

                val responseBody = response.body
                if (responseBody != null) {
                    if (isAuthCall) {
                        respMsg.append("\nBody: [скрыт: auth]")
                    } else {
                        try {
                            val source = responseBody.source()
                            source.request(Long.MAX_VALUE)
                            val buffer = source.buffer
                            val bodyString = buffer.clone().readUtf8()
                            val truncatedResp = if (bodyString.length > 1000) bodyString.take(1000) + "... [всего ${bodyString.length} симв.]" else bodyString
                            respMsg.append("\nBody: ").append(truncatedResp)
                        } catch (e: Exception) {
                            respMsg.append("\nBody: [Ошибка чтения тела ответа: ${e.message}]")
                        }
                    }
                }
                android.util.Log.d("CookingNetwork", respMsg.toString())
                response
            } catch (e: Exception) {
                val duration = System.currentTimeMillis() - startTime
                android.util.Log.e("CookingNetwork", "❌ [NETWORK ERROR] ${request.method} ${request.url} (${duration} ms): ${e.localizedMessage}", e)
                throw e
            }
        }
    }

    /** Базовый клиент с DNS-настройками и подробным логированием (только в debug). */
    private fun baseBuilder(context: Context): OkHttpClient.Builder {
        val builder = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
        if (BuildConfig.DEBUG) {
            builder.addInterceptor(DetailedLoggingInterceptor())
        }

        val netSettings = ExperimentalSettingsManager.getSettings(context)
        AppOkHttp.createDns(netSettings)?.let { builder.dns(it) }
        return builder
    }

    @Volatile
    private var cachedApi: CookingApiService? = null

    @Volatile
    private var cachedDnsKey: String? = null

    fun api(context: Context): CookingApiService {
        val netSettings = ExperimentalSettingsManager.getSettings(context)
        val dnsKey = "${netSettings.dnsMode}|${netSettings.customDnsUrl}"

        cachedApi?.let { if (cachedDnsKey == dnsKey) return it }

        synchronized(this) {
            cachedApi?.let { if (cachedDnsKey == dnsKey) return it }

            val client = baseBuilder(context)
                .addInterceptor(VersionBlockInterceptor())
                .addInterceptor(AuthInterceptor(context.applicationContext))
                .addInterceptor(VersionInterceptor())
                .build()

            val api = Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(CookingApiService::class.java)

            cachedApi = api
            cachedDnsKey = dnsKey
            return api
        }
    }
}
