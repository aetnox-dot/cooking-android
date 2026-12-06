package com.aetnox.cooking.ui.util

import android.content.Context
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class CustomCartItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String,
    val isChecked: Boolean = false,
    val quantity: String = ""
)

object CartManager {
    private const val PREFS_NAME = "cooking_cart_prefs"
    private const val KEY_CHECKED_KEYS = "cart_checked_keys"
    private const val KEY_CUSTOM_ITEMS = "cart_custom_items"
    private const val KEY_RECIPE_SERVINGS = "cart_recipe_servings"

    private val json = Json { ignoreUnknownKeys = true }

    // Observable Compose state
    val checkedKeys = mutableStateMapOf<String, Boolean>()
    val customItems = mutableStateOf<List<CustomCartItem>>(emptyList())
    val recipeServings = mutableStateMapOf<Long, Double>()

    @Volatile
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        val savedChecked = prefs.getStringSet(KEY_CHECKED_KEYS, emptySet()) ?: emptySet()
        val customJson = prefs.getString(KEY_CUSTOM_ITEMS, null)
        val items = if (!customJson.isNullOrBlank() && customJson != "[]") {
            runCatching { json.decodeFromString<List<CustomCartItem>>(customJson) }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        val servingsJson = prefs.getString(KEY_RECIPE_SERVINGS, null)
        val servingsMap = if (!servingsJson.isNullOrBlank() && servingsJson != "{}") {
            runCatching { json.decodeFromString<Map<Long, Double>>(servingsJson) }.getOrDefault(emptyMap())
        } else {
            emptyMap()
        }

        applyLoadedState(savedChecked, items, servingsMap)
    }

    suspend fun initAsync(context: Context) {
        if (initialized) return
        val appCtx = context.applicationContext
        val (savedChecked, items, servingsMap) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val checked = prefs.getStringSet(KEY_CHECKED_KEYS, emptySet())?.toSet() ?: emptySet()
            val customJson = prefs.getString(KEY_CUSTOM_ITEMS, null)
            val parsedItems = if (!customJson.isNullOrBlank() && customJson != "[]") {
                runCatching { json.decodeFromString<List<CustomCartItem>>(customJson) }.getOrDefault(emptyList())
            } else {
                emptyList()
            }
            val servingsJson = prefs.getString(KEY_RECIPE_SERVINGS, null)
            val parsedServings = if (!servingsJson.isNullOrBlank() && servingsJson != "{}") {
                runCatching { json.decodeFromString<Map<Long, Double>>(servingsJson) }.getOrDefault(emptyMap())
            } else {
                emptyMap()
            }
            Triple(checked, parsedItems, parsedServings)
        }
        applyLoadedState(savedChecked, items, servingsMap)
    }

    private fun applyLoadedState(
        savedChecked: Set<String>,
        items: List<CustomCartItem>,
        servingsMap: Map<Long, Double>
    ) {
        if (initialized) return
        checkedKeys.clear()
        savedChecked.forEach { checkedKeys[it] = true }
        customItems.value = items
        recipeServings.clear()
        recipeServings.putAll(servingsMap)
        initialized = true
    }

    fun ingredientKey(recipeId: Long, ingredientId: Long, ingredientName: String): String =
        "r_${recipeId}_${ingredientId}_${ingredientName.trim().lowercase()}"

    fun toggleCheckedKey(context: Context, key: String) {
        val current = checkedKeys[key] == true
        if (current) {
            checkedKeys.remove(key)
        } else {
            checkedKeys[key] = true
        }
        saveCheckedKeys(context)
    }

    fun setKeysChecked(context: Context, keys: Collection<String>, checked: Boolean) {
        if (keys.isEmpty()) return
        if (checked) {
            keys.forEach { checkedKeys[it] = true }
        } else {
            keys.forEach { checkedKeys.remove(it) }
        }
        saveCheckedKeys(context)
    }

    fun clearRecipeState(context: Context, recipeId: Long) {
        val prefix = "r_${recipeId}_"
        val keysToRemove = checkedKeys.keys.filter { it.startsWith(prefix) }
        var changedChecked = false
        if (keysToRemove.isNotEmpty()) {
            keysToRemove.forEach { checkedKeys.remove(it) }
            changedChecked = true
        }
        val changedServings = recipeServings.remove(recipeId) != null
        if (changedChecked) saveCheckedKeys(context)
        if (changedServings) saveRecipeServings(context)
    }

    fun isKeyChecked(key: String): Boolean {
        return checkedKeys[key] == true
    }

    fun addCustomItem(context: Context, name: String, quantity: String = "") {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        val newItem = CustomCartItem(name = trimmed, quantity = quantity.trim())
        val updated = customItems.value + newItem
        customItems.value = updated
        saveCustomItems(context)
    }

    fun toggleCustomItem(context: Context, id: String) {
        val updated = customItems.value.map {
            if (it.id == id) it.copy(isChecked = !it.isChecked) else it
        }
        customItems.value = updated
        saveCustomItems(context)
    }

    fun removeCustomItem(context: Context, id: String) {
        val updated = customItems.value.filter { it.id != id }
        customItems.value = updated
        saveCustomItems(context)
    }

    fun setRecipeServings(context: Context, recipeId: Long, servings: Double) {
        if (servings < 0.5) return
        recipeServings[recipeId] = servings
        saveRecipeServings(context)
    }

    fun getRecipeServings(recipeId: Long, defaultServings: Double): Double {
        return recipeServings[recipeId] ?: defaultServings
    }

    fun clearCheckedKeys(context: Context) {
        checkedKeys.clear()
        saveCheckedKeys(context)
        if (customItems.value.any { it.isChecked }) {
            customItems.value = customItems.value.map { if (it.isChecked) it.copy(isChecked = false) else it }
            saveCustomItems(context)
        }
    }

    fun clearCustomItems(context: Context) {
        customItems.value = emptyList()
        saveCustomItems(context)
    }

    fun clearAll(context: Context) {
        checkedKeys.clear()
        customItems.value = emptyList()
        recipeServings.clear()
        saveCheckedKeys(context)
        saveCustomItems(context)
        saveRecipeServings(context)
    }

    fun getBackupSnapshot(context: Context): Pair<List<CustomCartItem>, Set<String>> {
        init(context.applicationContext)
        return customItems.value.toList() to checkedKeys.filterValues { it }.keys.toSet()
    }

    fun restoreFromBackup(context: Context, items: List<CustomCartItem>, checked: Set<String>) {
        val appCtx = context.applicationContext
        init(appCtx)

        val currentItems = customItems.value.toMutableList()
        val existingIds = currentItems.map { it.id }.toMutableSet()
        val existingNames = currentItems.map { it.name.trim().lowercase() }.toMutableSet()

        items.forEach { item ->
            val normName = item.name.trim().lowercase()
            if (item.id !in existingIds && normName !in existingNames) {
                currentItems.add(item)
                existingIds.add(item.id)
                existingNames.add(normName)
            }
        }

        customItems.value = currentItems
        checked.forEach { key ->
            checkedKeys[key] = true
        }
        saveCustomItems(appCtx)
        saveCheckedKeys(appCtx)
    }

    private fun saveCheckedKeys(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_CHECKED_KEYS, checkedKeys.keys.toSet())
            .apply()
    }

    private fun saveCustomItems(context: Context) {
        val jsonStr = json.encodeToString(customItems.value)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CUSTOM_ITEMS, jsonStr)
            .apply()
    }

    private fun saveRecipeServings(context: Context) {
        val jsonStr = json.encodeToString(recipeServings.toMap())
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_RECIPE_SERVINGS, jsonStr)
            .apply()
    }
}
