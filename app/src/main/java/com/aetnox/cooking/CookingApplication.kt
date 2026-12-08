package com.aetnox.cooking

import android.app.Application
import android.graphics.Bitmap
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.aetnox.cooking.data.database.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Точка входа процесса: фоновый прогрев Room БД до первого кадра UI
 * и настройка общего Coil ImageLoader с кэшем в памяти и на диске.
 */
class CookingApplication : Application(), ImageLoaderFactory {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        com.aetnox.cooking.domain.analytics.AnalyticsManager.init(applicationContext)
        // Фоновый прогрев Room БД и токена сессии до первого кадра UI
        appScope.launch {
            runCatching { AppDatabase.getInstance(applicationContext) }
            runCatching { com.aetnox.cooking.data.remote.SessionManager.getToken(applicationContext) }
        }
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("coil_image_cache"))
                    .maxSizeBytes(50L * 1024L * 1024L)
                    .build()
            }
            .bitmapConfig(Bitmap.Config.ARGB_8888)
            .allowHardware(true)
            .respectCacheHeaders(false)
            .build()
    }
}
