package com.aetnox.cooking.data.remote

import android.os.Build

object DeviceUtils {
    /** Проверка, является ли устройство гаджетом Nothing OS (Nothing Phone). */
    fun isNothingDevice(): Boolean {
        val manufacturer = Build.MANUFACTURER ?: ""
        val brand = Build.BRAND ?: ""
        val model = Build.MODEL ?: ""
        return manufacturer.contains("Nothing", ignoreCase = true) ||
                brand.contains("Nothing", ignoreCase = true) ||
                model.contains("Nothing", ignoreCase = true)
    }
}
