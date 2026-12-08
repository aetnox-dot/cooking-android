package com.aetnox.cooking.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.aetnox.cooking.data.dao.RecipeDao
import com.aetnox.cooking.data.entity.IngredientEntity
import com.aetnox.cooking.data.entity.RecipeEntity
import com.aetnox.cooking.data.entity.ServerNotificationEntity
import com.aetnox.cooking.data.entity.RecipeTagCrossRef
import com.aetnox.cooking.data.entity.StepEntity
import com.aetnox.cooking.data.entity.TagEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

import androidx.room.migration.Migration

import com.aetnox.cooking.data.dao.FavoriteAuthorDao
import com.aetnox.cooking.data.dao.LocalCollectionDao
import com.aetnox.cooking.data.dao.SyncTombstoneDao
import com.aetnox.cooking.data.dao.TranslatedRecipeCacheDao
import com.aetnox.cooking.data.entity.FavoriteAuthorEntity
import com.aetnox.cooking.data.entity.LocalCollectionEntity
import com.aetnox.cooking.data.entity.LocalCollectionRecipeCrossRef
import com.aetnox.cooking.data.entity.RecipeFtsEntity
import com.aetnox.cooking.data.entity.SyncTombstoneEntity
import com.aetnox.cooking.data.entity.TranslatedRecipeCacheEntity

@Database(
    entities = [
        RecipeEntity::class,
        IngredientEntity::class,
        StepEntity::class,
        TagEntity::class,
        RecipeTagCrossRef::class,
        RecipeFtsEntity::class,
        FavoriteAuthorEntity::class,
        LocalCollectionEntity::class,
        LocalCollectionRecipeCrossRef::class,
                SyncTombstoneEntity::class,
        ServerNotificationEntity::class,
        TranslatedRecipeCacheEntity::class
    ],
    version = 13,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun recipeDao(): RecipeDao
    abstract fun favoriteAuthorDao(): FavoriteAuthorDao
    abstract fun localCollectionDao(): LocalCollectionDao
    abstract fun syncTombstoneDao(): SyncTombstoneDao
    abstract fun serverNotificationDao(): ServerNotificationDao
    abstract fun translatedRecipeCacheDao(): TranslatedRecipeCacheDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE recipes ADD COLUMN is_favorite INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE recipes ADD COLUMN cloudId TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE recipes ADD COLUMN cloudAccessCode TEXT DEFAULT NULL")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE recipes ADD COLUMN is_in_cart INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE recipes ADD COLUMN recipe_id TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE recipes ADD COLUMN content_hash TEXT NOT NULL DEFAULT ''")

                db.query("SELECT id, cloudId FROM recipes").use { cursor ->
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(0)
                        val cloudId = if (!cursor.isNull(1)) cursor.getString(1) else null
                        val rcpId = RecipeEntity.generateRecipeId(cloudId)
                        db.execSQL("UPDATE recipes SET recipe_id = ? WHERE id = ?", arrayOf<Any>(rcpId, id))
                    }
                }

                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_recipes_recipe_id ON recipes (recipe_id)")
                db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS recipes_fts USING FTS4(recipeId, title, ingredients, chefNotes, tags)")
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS favorite_authors (
                        authorSlug TEXT NOT NULL PRIMARY KEY,
                        displayName TEXT NOT NULL,
                        addedAt INTEGER NOT NULL,
                        lastCheckedAt INTEGER NOT NULL
                    )
                """.trimIndent())
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS local_collections (
                        collectionId TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        description TEXT NOT NULL DEFAULT '',
                        slug TEXT NOT NULL DEFAULT '',
                        isPublic INTEGER NOT NULL DEFAULT 1,
                        accessCode TEXT DEFAULT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                """.trimIndent())

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS local_collection_recipe_cross_ref (
                        collectionId TEXT NOT NULL,
                        recipeId TEXT NOT NULL,
                        orderIndex INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY(collectionId, recipeId)
                    )
                """.trimIndent())
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE local_collections ADD COLUMN coverUri TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE local_collections ADD COLUMN isCloud INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS sync_tombstones (
                        recipe_id TEXT NOT NULL PRIMARY KEY,
                        deleted_at INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("ALTER TABLE recipes ADD COLUMN last_synced_hash TEXT DEFAULT NULL")
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS local_collection_recipe_cross_ref_new (
                        collectionId TEXT NOT NULL,
                        recipeId TEXT NOT NULL,
                        orderIndex INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY(collectionId, recipeId)
                    )
                """.trimIndent())
                db.execSQL("""
                    INSERT OR IGNORE INTO local_collection_recipe_cross_ref_new (collectionId, recipeId, orderIndex)
                    SELECT 
                        cr.collectionId,
                        COALESCE(
                            CASE 
                                WHEN cr.recipeId GLOB '[0-9]*' THEN (SELECT r.recipe_id FROM recipes r WHERE r.id = CAST(cr.recipeId AS INTEGER))
                                ELSE cr.recipeId 
                            END, 
                            cr.recipeId
                        ) as targetRecipeId,
                        cr.orderIndex
                    FROM local_collection_recipe_cross_ref cr
                """.trimIndent())
                db.execSQL("DROP TABLE IF EXISTS local_collection_recipe_cross_ref")
                db.execSQL("ALTER TABLE local_collection_recipe_cross_ref_new RENAME TO local_collection_recipe_cross_ref")
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `server_notifications` (
                        `id` TEXT NOT NULL, 
                        `title` TEXT NOT NULL, 
                        `body` TEXT NOT NULL, 
                        `type` TEXT NOT NULL, 
                        `receivedAt` INTEGER NOT NULL, 
                        `isRead` INTEGER NOT NULL, 
                        PRIMARY KEY(`id`)
                    )
                """.trimIndent())
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE recipes ADD COLUMN description TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE ingredients ADD COLUMN refId INTEGER NOT NULL DEFAULT 0")

                // Assign sequential refId (1..N) per recipe ordered by orderIndex, id
                val updates = mutableListOf<Pair<Int, Long>>()
                db.query("SELECT id, recipeId FROM ingredients ORDER BY recipeId ASC, orderIndex ASC, id ASC").use { cursor ->
                    var currentRecipeId = -1L
                    var counter = 0
                    while (cursor.moveToNext()) {
                        val ingId = cursor.getLong(0)
                        val rcpId = cursor.getLong(1)
                        if (rcpId != currentRecipeId) {
                            currentRecipeId = rcpId
                            counter = 0
                        }
                        counter++
                        updates.add(counter to ingId)
                    }
                }
                for ((refId, ingId) in updates) {
                    db.execSQL("UPDATE ingredients SET refId = ? WHERE id = ?", arrayOf<Any>(refId, ingId))
                }
            }
        }

        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `translated_recipes_cache` (
                        `recipe_id` TEXT NOT NULL,
                        `target_lang` TEXT NOT NULL,
                        `content_hash` TEXT NOT NULL,
                        `translated_payload_json` TEXT NOT NULL,
                        `source_provider` TEXT NOT NULL DEFAULT 'server',
                        `created_at` INTEGER NOT NULL,
                        PRIMARY KEY(`recipe_id`, `target_lang`, `content_hash`)
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_translated_recipes_cache_recipe_id` ON `translated_recipes_cache` (`recipe_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_translated_recipes_cache_created_at` ON `translated_recipes_cache` (`created_at`)")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "cooking_recipes.db"
                )
                    .addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13)
                    .fallbackToDestructiveMigration()
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                runCatching {
                                    val database = getInstance(context)
                                    val sample = SampleData.createSampleRecipeData()
                                    database.recipeDao().saveFullRecipe(
                                        recipe = sample.recipe,
                                        ingredients = sample.ingredients,
                                        steps = sample.steps,
                                        tags = sample.tags
                                    )
                                }.onFailure { e ->
                                    com.aetnox.cooking.ui.util.AppLogger.e("DB", "Failed to populate sample data", e)
                                }
                            }
                        }

                        override fun onDestructiveMigration(db: SupportSQLiteDatabase) {
                            super.onDestructiveMigration(db)
                            // Страховка: если схема изменится без миграции, сначала
                            // сохраняем всю БД в JSON-файл, и только потом Room её стирает.
                            runCatching { dumpAllTablesToFile(context, db) }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }

        /**
         * Схемо-независимый дамп всех таблиц (SELECT * с именами колонок).
         * Работает даже тогда, когда entity-классы уже не соответствуют старой схеме.
         */
        private fun dumpAllTablesToFile(context: Context, db: SupportSQLiteDatabase) {
            val root = org.json.JSONObject()
            db.query(
                "SELECT name FROM sqlite_master WHERE type = 'table' " +
                    "AND name NOT LIKE 'sqlite_%' AND name != 'android_metadata'"
            ).use { tables ->
                while (tables.moveToNext()) {
                    val tableName = tables.getString(0)
                    val rows = org.json.JSONArray()
                    db.query("SELECT * FROM \"$tableName\"").use { cursor ->
                        while (cursor.moveToNext()) {
                            val row = org.json.JSONObject()
                            for (i in 0 until cursor.columnCount) {
                                row.put(cursor.getColumnName(i), cursor.getString(i))
                            }
                            rows.put(row)
                        }
                    }
                    root.put(tableName, rows)
                }
            }
            val file = java.io.File(context.filesDir, "destructive_migration_backup.json")
            file.writeText(
                org.json.JSONObject()
                    .put("dumpedAt", System.currentTimeMillis())
                    .put("warning", "База была пересоздана после изменения схемы. Импортируйте данные вручную.")
                    .put("tables", root)
                    .toString()
            )
            android.util.Log.w("AppDatabase", "Деструктивная миграция: данные сохранены в ${file.absolutePath}")
        }
    }
}
