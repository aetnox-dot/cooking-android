package com.aetnox.cooking.data.repository

import com.aetnox.cooking.data.dao.RecipeDao
import com.aetnox.cooking.data.database.SampleData
import com.aetnox.cooking.data.entity.IngredientEntity
import com.aetnox.cooking.data.entity.RecipeEntity
import com.aetnox.cooking.data.entity.StepEntity
import com.aetnox.cooking.data.entity.TagEntity
import com.aetnox.cooking.data.relation.RecipeWithDetails
import com.aetnox.cooking.domain.exporter.RecipeExporter
import com.aetnox.cooking.ui.util.AppLogger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class RecipeRepository(
    val recipeDao: RecipeDao,
    val favoriteAuthorDao: com.aetnox.cooking.data.dao.FavoriteAuthorDao? = null,
    val localCollectionDao: com.aetnox.cooking.data.dao.LocalCollectionDao? = null,
    val syncTombstoneDao: com.aetnox.cooking.data.dao.SyncTombstoneDao? = null,
    val backendRepo: com.aetnox.cooking.data.remote.BackendRepository? = null
) {

    val allRecipes: Flow<List<RecipeWithDetails>> = recipeDao.getAllRecipesWithDetails()
    val allTags: Flow<List<TagEntity>> = recipeDao.getAllTags()

    suspend fun getAllRecipesSync(): List<RecipeWithDetails> = recipeDao.getAllRecipesWithDetailsSync()

    fun searchRecipesFts(query: String): Flow<List<RecipeWithDetails>> {
        val sanitized = query.trim().replace(Regex("[*\"']"), "")
        val ftsQuery = if (sanitized.isNotBlank()) "*$sanitized*" else ""
        return if (ftsQuery.isNotBlank()) recipeDao.searchRecipesFts(ftsQuery) else allRecipes
    }

    suspend fun getRecipeById(id: Long): Flow<RecipeWithDetails?> {
        return recipeDao.getRecipeWithDetailsById(id)
    }

    suspend fun getRecipeByGlobalId(recipeId: String): RecipeWithDetails? {
        return recipeDao.getRecipeWithDetailsByGlobalIdSync(recipeId)
    }

    data class LegacyTimerMigratedStep(
        val stepNumber: Int,
        val addedToken: String,
        val stepPreview: String
    )

    data class LegacyTimerMigrationEntry(
        val recipeId: Long,
        val recipeTitle: String,
        val steps: List<LegacyTimerMigratedStep>
    )

    data class LegacyTimerMigrationReport(
        val scannedRecipesCount: Int,
        val scannedStepsCount: Int,
        val updatedRecipesCount: Int,
        val updatedStepsCount: Int,
        val entries: List<LegacyTimerMigrationEntry>
    )

    suspend fun migrateAllLegacyTimersWithReport(context: android.content.Context): LegacyTimerMigrationReport =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val allRecipes = recipeDao.getAllRecipesWithDetailsSync()
            var scannedSteps = 0
            var updatedSteps = 0
            val entries = mutableListOf<LegacyTimerMigrationEntry>()
            val now = System.currentTimeMillis()

            for (details in allRecipes) {
                val recipe = details.recipe
                val sortedSteps = details.steps.sortedBy { it.stepNumber }
                scannedSteps += sortedSteps.size

                val migratedSteps = mutableListOf<LegacyTimerMigratedStep>()
                val newStepsForHash = mutableListOf<StepEntity>()

                for (step in sortedSteps) {
                    val detected = com.aetnox.cooking.domain.timer.TimerParser.detectLegacyTimer(step.instructionText)
                    if (detected != null) {
                        val trimmed = step.instructionText.trimEnd()
                        val updatedText = if (trimmed.isEmpty()) detected.token else "$trimmed ${detected.token}"
                        val updatedStep = step.copy(instructionText = updatedText)
                        recipeDao.updateStep(updatedStep)
                        newStepsForHash.add(updatedStep)
                        updatedSteps++
                        migratedSteps.add(
                            LegacyTimerMigratedStep(
                                stepNumber = step.stepNumber,
                                addedToken = detected.token,
                                stepPreview = updatedText.take(120)
                            )
                        )
                    } else {
                        newStepsForHash.add(step)
                    }
                }

                if (migratedSteps.isNotEmpty()) {
                    val computedHash = com.aetnox.cooking.data.entity.RecipeContentHasher.computeHash(
                        title = recipe.title,
                        baseServings = recipe.baseServings,
                        yieldUnit = recipe.yieldUnit,
                        ingredients = details.ingredients,
                        steps = newStepsForHash,
                        notes = recipe.notes,
                        chefNotes = "${recipe.chefHeatingType} ${recipe.chefTemperature} ${recipe.chefTiming} ${recipe.chefReadinessSign} ${recipe.postCookNote}"
                    )
                    recipeDao.updateRecipeTimestampAndHash(recipe.id, now, computedHash)
                    entries.add(
                        LegacyTimerMigrationEntry(
                            recipeId = recipe.id,
                            recipeTitle = recipe.title,
                            steps = migratedSteps
                        )
                    )
                }
            }

            val prefs = context.applicationContext.getSharedPreferences("legacy_migration_prefs", android.content.Context.MODE_PRIVATE)
            prefs.edit().putBoolean("legacy_timers_migrated", true).apply()
            AppLogger.d("MIGRATION", "Batch legacy timer scan finished: scannedRecipes=${allRecipes.size}, updatedRecipes=${entries.size}, updatedSteps=$updatedSteps")

            LegacyTimerMigrationReport(
                scannedRecipesCount = allRecipes.size,
                scannedStepsCount = scannedSteps,
                updatedRecipesCount = entries.size,
                updatedStepsCount = updatedSteps,
                entries = entries
            )
        }

        suspend fun runLegacyTimerMigration(context: android.content.Context) =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val prefs = context.applicationContext.getSharedPreferences("legacy_migration_prefs", android.content.Context.MODE_PRIVATE)
            if (prefs.getBoolean("legacy_timers_migrated", false)) return@withContext

            try {
                migrateAllLegacyTimersWithReport(context)
                AppLogger.d("MIGRATION", "Legacy text timers migrated to #[...] format successfully.")
            } catch (e: Exception) {
                AppLogger.e("MIGRATION", "Failed to migrate legacy timers: ${e.message}")
            }
        }

    /**
     * Одноразовая миграция ссылок ингредиентов: присваивает refId (1..N) тем, у кого refId <= 0,
     * и переводит токены @[Название] / @{Название} в шагах к виду @[#refId].
     */
    suspend fun migrateLegacyIngredientReferences(): Int =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val allRecipes = recipeDao.getAllRecipesWithDetailsSync()
            var updatedCount = 0
            for (item in allRecipes) {
                var ingChanged = false
                var nextRef = (item.ingredients.maxOfOrNull { it.refId } ?: 0).coerceAtLeast(0)
                val updatedIngredients = item.ingredients.sortedBy { it.orderIndex }.map { ing ->
                    if (ing.refId > 0) {
                        ing
                    } else {
                        ingChanged = true
                        ing.copy(refId = ++nextRef)
                    }
                }
                var stepsChanged = false
                val updatedSteps = item.steps.sortedBy { it.stepNumber }.map { step ->
                    val migratedText = com.aetnox.cooking.domain.parser.StepTokenParser.migrateStepTokensToRefIds(
                        step.instructionText,
                        updatedIngredients
                    )
                    if (migratedText != step.instructionText) {
                        stepsChanged = true
                        step.copy(instructionText = migratedText)
                    } else {
                        step
                    }
                }
                if (ingChanged || stepsChanged) {
                    recipeDao.saveFullRecipe(
                        recipe = item.recipe,
                        ingredients = updatedIngredients,
                        steps = updatedSteps,
                        tags = item.tags.map { it.name },
                        preserveUpdatedAt = true
                    )
                    updatedCount++
                }
            }
            updatedCount
        }

    suspend fun getRecipeByAnyId(recipeId: String): RecipeWithDetails? {
        val longId = recipeId.toLongOrNull()
        if (longId != null) {
            val byId = recipeDao.getRecipeWithDetailsByIdSync(longId)
            if (byId != null) return byId
        }
        val byGlobal = recipeDao.getRecipeWithDetailsByGlobalIdSync(recipeId)
        if (byGlobal != null) return byGlobal
        val byRcpPrefix = if (!recipeId.startsWith("rcp_")) recipeDao.getRecipeWithDetailsByGlobalIdSync("rcp_$recipeId") else null
        if (byRcpPrefix != null) return byRcpPrefix
        return recipeDao.getRecipeWithDetailsByCloudIdSync(recipeId)
    }

    fun getAllFavoriteAuthors(): Flow<List<com.aetnox.cooking.data.entity.FavoriteAuthorEntity>> {
        return favoriteAuthorDao?.getAllFavoriteAuthors() ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }

    suspend fun getAllFavoriteAuthorsSync(): List<com.aetnox.cooking.data.entity.FavoriteAuthorEntity> {
        return favoriteAuthorDao?.getAllFavoriteAuthorsSync().orEmpty()
    }

    suspend fun isAuthorFavorite(authorSlug: String): Boolean {
        return favoriteAuthorDao?.isAuthorFavoriteSync(authorSlug) ?: false
    }

    suspend fun toggleFavoriteAuthor(authorSlug: String, displayName: String): Boolean {
        val dao = favoriteAuthorDao ?: return false
        val isFav = dao.isAuthorFavoriteSync(authorSlug)
        if (isFav) {
            dao.deleteFavoriteAuthor(authorSlug)
            return false
        } else {
            dao.insertFavoriteAuthor(com.aetnox.cooking.data.entity.FavoriteAuthorEntity(authorSlug = authorSlug, displayName = displayName))
            return true
        }
    }

    fun getRecipeByIdFlow(id: Long): Flow<RecipeWithDetails?> {
        return recipeDao.getRecipeWithDetailsById(id)
    }

    suspend fun getRecipeByIdSync(id: Long): RecipeWithDetails? {
        return recipeDao.getRecipeWithDetailsByIdSync(id)
    }

    suspend fun saveRecipe(
        recipe: RecipeEntity,
        ingredients: List<IngredientEntity>,
        steps: List<StepEntity>,
        tags: List<String>
    ): Long {
        AppLogger.d("REPO", "saveRecipe: title='${recipe.title}', ingredientsCount=${ingredients.size}, stepsCount=${steps.size}")
        return recipeDao.saveFullRecipe(recipe, ingredients, steps, tags)
    }

    suspend fun addSampleDemoRecipe(): Long {
        AppLogger.i("REPO", "addSampleDemoRecipe: creating sample cinnamon buns recipe")
        val sample = SampleData.createSampleRecipeData()
        return recipeDao.saveFullRecipe(
            recipe = sample.recipe,
            ingredients = sample.ingredients,
            steps = sample.steps,
            tags = sample.tags
        )
    }

    suspend fun getOrCreateSampleRecipeId(): Long {
        val all = recipeDao.getAllRecipesWithDetailsSync()
        val existingSample = all.find {
            it.recipe.title.contains("Булочки", ignoreCase = true) ||
            it.recipe.title.contains("Cinnamon", ignoreCase = true) ||
            it.recipe.title.contains("Брауни", ignoreCase = true) ||
            it.tags.any { tag -> tag.name.equals("Образец", ignoreCase = true) || tag.name.equals("Sample", ignoreCase = true) }
        }
        val id = existingSample?.recipe?.id ?: addSampleDemoRecipe()
        AppLogger.d("REPO", "getOrCreateSampleRecipeId: resultId=$id")
        return id
    }

    suspend fun updateRecipeFavorite(recipeId: Long, isFavorite: Boolean) {
        AppLogger.d("REPO", "updateRecipeFavorite: recipeId=$recipeId, isFavorite=$isFavorite")
        recipeDao.updateFavoriteStatus(recipeId, isFavorite)
    }

    suspend fun translateAndSaveLocalRecipe(
        context: android.content.Context,
        recipeId: Long,
        targetLang: String
    ): Result<Unit> {
        return try {
        val recipeWithDetails = recipeDao.getRecipeWithDetailsByIdSync(recipeId)
            ?: return Result.failure(IllegalStateException("Recipe not found"))

        val cleanTarget = com.google.mlkit.nl.translate.TranslateLanguage.fromLanguageTag(targetLang) ?: targetLang

        // Мигрируем legacy-ссылки @[Название (Группа)] / @{Название} в стабильные @[#refId] до перевода,
        // чтобы чипсы в шагах всегда синхронизировались с переведёнными ингредиентами.
        val migratedSteps = recipeWithDetails.steps.map { step ->
            val migratedText = com.aetnox.cooking.domain.parser.StepTokenParser.migrateStepTokensToRefIds(
                step.instructionText,
                recipeWithDetails.ingredients
            )
            if (migratedText != step.instructionText) step.copy(instructionText = migratedText) else step
        }
        val migratedDetails = recipeWithDetails.copy(steps = migratedSteps)

        val foreignLang = com.aetnox.cooking.domain.translation.RecipeTranslator.detectRecipeForeignLanguage(
            migratedDetails,
            cleanTarget
        )

        val engineMode = com.aetnox.cooking.domain.translation.HyTranslationModelManager.getEngineMode(context)
        val useHyMt = engineMode == com.aetnox.cooking.domain.translation.TranslationEngineMode.QUALITY_HY_MT &&
            com.aetnox.cooking.domain.translation.HyTranslationModelManager.isModelDownloaded(context)

        if (!useHyMt && foreignLang != null) {
            val dlSource = com.aetnox.cooking.domain.translation.MlKitLanguageManager.downloadModel(foreignLang)
            val dlTarget = com.aetnox.cooking.domain.translation.MlKitLanguageManager.downloadModel(cleanTarget)
            if (dlSource.isFailure || dlTarget.isFailure) {
                return Result.failure(
                    IllegalStateException(
                        com.aetnox.cooking.ui.util.AppLocaleManager.tr(
                            "Не удалось скачать языковой пакет ML Kit",
                            "Failed to download ML Kit language pack"
                        )
                    )
                )
            }
        }

        val batch = com.aetnox.cooking.domain.translation.RecipeTranslator.translateRecipeBatch(
            context = context,
            recipe = recipeWithDetails.recipe,
            ingredients = recipeWithDetails.ingredients,
            steps = migratedSteps,
            tags = recipeWithDetails.tags.map { it.name },
            targetLanguage = cleanTarget
        )

        val transIngredients = recipeWithDetails.ingredients.mapIndexed { idx, ing ->
            val transUnit = batch.ingredientUnitsEn.getOrNull(idx)?.takeIf { it.isNotBlank() } ?: ing.unit
            val rawSel = ing.selectedUnit.ifBlank { ing.unit }
            val transSel = batch.ingredientSelectedUnitsEn.getOrNull(idx)?.takeIf { it.isNotBlank() }
                ?: if (ing.selectedUnit == ing.unit || ing.selectedUnit.isBlank()) transUnit else rawSel
            ing.copy(
                name = batch.ingredientsEn.getOrNull(idx)?.takeIf { it.isNotBlank() } ?: ing.name,
                unit = transUnit,
                selectedUnit = transSel,
                note = batch.ingredientNotesEn.getOrNull(idx)?.ifBlank { ing.note } ?: ing.note,
                groupName = batch.ingredientGroupsEn.getOrNull(idx)?.ifBlank { ing.groupName } ?: ing.groupName
            )
        }
        val transSteps = migratedSteps.mapIndexed { idx, step ->
            step.copy(instructionText = batch.stepsEn.getOrNull(idx)?.takeIf { it.isNotBlank() } ?: step.instructionText)
        }
        val orig = recipeWithDetails.recipe
        val updatedRecipe = orig.copy(
            title = batch.titleEn.ifBlank { orig.title },
            description = batch.descriptionEn.ifBlank { orig.description },
            yieldUnit = batch.yieldUnitEn.ifBlank { orig.yieldUnit },
            chefHeatingType = batch.chefHeatingTypeEn.ifBlank { orig.chefHeatingType },
            chefTemperature = batch.chefTemperatureEn.ifBlank { orig.chefTemperature },
            chefTiming = batch.chefTimingEn.ifBlank { orig.chefTiming },
            chefReadinessSign = batch.chefReadinessSignEn.ifBlank { orig.chefReadinessSign },
            notes = batch.notesEn.ifBlank { orig.notes },
            postCookNote = batch.postCookNoteEn.ifBlank { orig.postCookNote },
            rawNotes = batch.rawNotesEn.ifBlank { orig.rawNotes },
            updatedAt = System.currentTimeMillis()
        )

        recipeDao.saveFullRecipe(
            recipe = updatedRecipe,
            ingredients = transIngredients,
            steps = transSteps,
            tags = batch.tagsEn.ifEmpty { recipeWithDetails.tags.map { it.name } }
        )

        Result.success(Unit)
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
    }

    suspend fun updateRecipeCartStatus(recipeId: Long, isInCart: Boolean) {
        AppLogger.d("REPO", "updateRecipeCartStatus: recipeId=$recipeId, isInCart=$isInCart")
        recipeDao.updateCartStatus(recipeId, isInCart)
    }

    suspend fun clearCartRecipes() {
        AppLogger.d("REPO", "clearCartRecipes")
        recipeDao.clearAllCartRecipes()
    }

    suspend fun updateRecipeCloudInfo(recipeId: Long, cloudId: String?, cloudAccessCode: String?) {
        recipeDao.updateCloudInfo(recipeId, cloudId, cloudAccessCode)
    }

    suspend fun updateRecipeStatusAndRating(
        recipeId: Long,
        status: String,
        rating: Int,
        postCookNote: String
    ) {
        val recipeWithDetails = recipeDao.getRecipeWithDetailsByIdSync(recipeId) ?: return
        val r = recipeWithDetails.recipe
        val chefNotes = "${r.chefHeatingType} ${r.chefTemperature} ${r.chefTiming} ${r.chefReadinessSign} $postCookNote"
        val computedHash = com.aetnox.cooking.data.entity.RecipeContentHasher.computeHash(
            title = r.title,
            baseServings = r.baseServings,
            yieldUnit = r.yieldUnit,
            ingredients = recipeWithDetails.ingredients,
            steps = recipeWithDetails.steps,
            notes = r.notes,
            chefNotes = chefNotes,
            description = r.description
        )
        val updated = r.copy(
            status = status,
            rating = rating,
            postCookNote = postCookNote,
            updatedAt = System.currentTimeMillis(),
            contentHash = computedHash
        )
        recipeDao.updateRecipe(updated)
    }

    suspend fun updateIngredientSelectedUnit(ingredientId: Long, recipeId: Long, selectedUnit: String) {
        val recipeWithDetails = recipeDao.getRecipeWithDetailsByIdSync(recipeId) ?: return
        val updatedIngredients = recipeWithDetails.ingredients.map { ing ->
            if (ing.id == ingredientId) ing.copy(selectedUnit = selectedUnit) else ing
        }
        recipeDao.insertIngredients(updatedIngredients)
    }

    suspend fun removeTombstonesForRecipe(recipeId: String, cloudId: String? = null) {
        if (recipeId.isNotBlank()) syncTombstoneDao?.deleteTombstone(recipeId)
        if (!cloudId.isNullOrBlank()) syncTombstoneDao?.deleteTombstone(cloudId)
    }

    suspend fun deleteRecipe(id: Long) {
        val recipe = recipeDao.getRecipeWithDetailsByIdSync(id)?.recipe
        if (recipe != null) {
            val rcpId = if (recipe.recipeId.isNotBlank()) recipe.recipeId else RecipeEntity.generateRecipeId(recipe.cloudId)
            syncTombstoneDao?.insertTombstone(com.aetnox.cooking.data.entity.SyncTombstoneEntity(recipeId = rcpId, deletedAt = System.currentTimeMillis()))
            if (!recipe.cloudId.isNullOrBlank()) {
                syncTombstoneDao?.insertTombstone(com.aetnox.cooking.data.entity.SyncTombstoneEntity(recipeId = recipe.cloudId, deletedAt = System.currentTimeMillis()))
            }
        }
        recipeDao.deleteRecipeWithFts(id)
    }

    suspend fun exportFullBackupJson(): String {
        val allRecipes = recipeDao.getAllRecipesWithDetailsSync()
        val allCols = localCollectionDao?.getAllCollectionsSync().orEmpty()
        val exportCols = allCols.map { col ->
            val rIds = localCollectionDao?.getRecipeIdsForCollection(col.collectionId).orEmpty()
            com.aetnox.cooking.domain.exporter.ExportableCollection(
                collectionId = col.collectionId,
                title = col.title,
                description = col.description,
                slug = col.slug,
                isPublic = col.isPublic,
                accessCode = col.accessCode,
                createdAt = col.createdAt,
                updatedAt = col.updatedAt,
                coverUri = col.coverUri,
                isCloud = col.isCloud,
                recipeIds = rIds
            )
        }
        val allAuthors = favoriteAuthorDao?.getAllFavoriteAuthorsSync().orEmpty()
        val exportAuthors = allAuthors.map { a ->
            com.aetnox.cooking.domain.exporter.ExportableAuthor(
                authorSlug = a.authorSlug,
                displayName = a.displayName,
                addedAt = a.addedAt,
                lastCheckedAt = a.lastCheckedAt
            )
        }
        return RecipeExporter.exportDatabaseToJson(
            recipes = allRecipes,
            collections = exportCols,
            authors = exportAuthors
        )
    }

    suspend fun exportSingleRecipeJson(recipeId: Long): String {
        val recipeWithDetails = recipeDao.getRecipeWithDetailsByIdSync(recipeId)
            ?: throw IllegalStateException("Рецепт №$recipeId не найден")
        return RecipeExporter.exportSingleRecipeToJson(recipeWithDetails)
    }

    suspend fun importFullBackupJson(jsonStr: String) {
        val imported = RecipeExporter.importDatabaseFromJson(jsonStr)
        val importedRecipes = imported.recipes.map { RecipeExporter.exportableToRecipeWithDetails(it) }
        recipeDao.replaceAllData(importedRecipes)

        if (imported.collections.isNotEmpty() && localCollectionDao != null) {
            imported.collections.forEach { c ->
                val colEntity = com.aetnox.cooking.data.entity.LocalCollectionEntity(
                    collectionId = c.collectionId,
                    title = c.title,
                    description = c.description,
                    slug = c.slug,
                    isPublic = c.isPublic,
                    accessCode = c.accessCode,
                    createdAt = c.createdAt,
                    updatedAt = c.updatedAt,
                    coverUri = c.coverUri,
                    isCloud = c.isCloud
                )
                localCollectionDao.saveCollectionWithRecipes(colEntity, c.recipeIds)
            }
        }

        if (imported.authors.isNotEmpty() && favoriteAuthorDao != null) {
            imported.authors.forEach { a ->
                val authorEntity = com.aetnox.cooking.data.entity.FavoriteAuthorEntity(
                    authorSlug = a.authorSlug,
                    displayName = a.displayName,
                    addedAt = a.addedAt,
                    lastCheckedAt = a.lastCheckedAt
                )
                favoriteAuthorDao.insertFavoriteAuthor(authorEntity)
            }
        }
    }

    suspend fun importSingleRecipeJson(jsonStr: String): Long {
        val imported = RecipeExporter.importSingleRecipeFromJson(jsonStr)
        return recipeDao.saveFullRecipe(
            recipe = imported.recipe,
            ingredients = imported.ingredients,
            steps = imported.steps,
            tags = imported.tags.map { it.name }
        )
    }

    /**
     * Импортирует один рецепт (.json) или пакет рецептов (FullDatabaseExport) с добавлением
     * в существующую базу без удаления текущих рецептов.
     */
    suspend fun importRecipesJsonMerge(jsonStr: String): List<Long> {
        val bundle = runCatching { RecipeExporter.importDatabaseFromJson(jsonStr) }.getOrNull()
        if (bundle != null && bundle.recipes.isNotEmpty()) {
            return bundle.recipes.map { exp ->
                val details = RecipeExporter.exportableToRecipeWithDetails(exp)
                recipeDao.saveFullRecipe(
                    recipe = details.recipe,
                    ingredients = details.ingredients,
                    steps = details.steps,
                    tags = details.tags.map { it.name }
                )
            }
        }
        return listOf(importSingleRecipeJson(jsonStr))
    }

    suspend fun uploadCloudBackup(context: android.content.Context): Result<com.aetnox.cooking.data.remote.model.CloudBackupUploadResponse> {
        return try {
            val all = recipeDao.getAllRecipesWithDetailsSync()
            if (all.size > 500) {
                return Result.failure(IllegalStateException("В вашей базе данных ${all.size} рецептов. Облачный бэкап поддерживает максимум 500 рецептов."))
            }
            val dtos = all.map { RecipeExporter.recipeToBackupDto(it) }
            val repo = com.aetnox.cooking.data.remote.BackendRepository(context.applicationContext)
            repo.uploadCloudBackup(dtos)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun restoreCloudBackup(context: android.content.Context): Result<Int> {
        return try {
            val repo = com.aetnox.cooking.data.remote.BackendRepository(context.applicationContext)
            val res = repo.getCloudBackup().getOrThrow()
            if (!res.exists || res.recipes.isEmpty()) {
                return Result.failure(IllegalStateException("Облачный бэкап отсутствует"))
            }
            val imported = res.recipes.map { RecipeExporter.backupDtoToRecipeWithDetails(it) }
            recipeDao.replaceAllData(imported)
            Result.success(imported.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getCloudBackupStatus(context: android.content.Context): Result<com.aetnox.cooking.data.remote.model.CloudBackupGetResponse> {
        return try {
            val repo = com.aetnox.cooking.data.remote.BackendRepository(context.applicationContext)
            repo.getCloudBackup()
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun applyProposedPatch(
        recipeId: Long,
        patch: com.aetnox.cooking.data.remote.model.ProposedUpdatePatchDto
    ): RecipeWithDetails {
        val current = recipeDao.getRecipeWithDetailsByIdSync(recipeId)
            ?: throw IllegalStateException("Рецепт №$recipeId не найден")

        val r = current.recipe

        fun isSummaryText(text: String?): Boolean {
            if (text.isNullOrBlank()) return true
            val trimmed = text.trim()
            if (patch.changeSummary?.trim()?.equals(trimmed, ignoreCase = true) == true) return true
            val lower = trimmed.lowercase()
            return lower.startsWith("изменил") || lower.startsWith("обновил") ||
                    lower.startsWith("по запросу") || lower.startsWith("пользователь") ||
                    lower.startsWith("добавил") || lower.startsWith("удалил")
        }

        val newNotes = if ((patch.notes != null) && !isSummaryText(patch.notes)) patch.notes else r.notes
        val newPostCookNote = if ((patch.postCookNote != null) && !isSummaryText(patch.postCookNote)) patch.postCookNote else r.postCookNote

        val updatedRecipe = r.copy(
            title = patch.title?.ifBlank { null } ?: r.title,
            postCookNote = newPostCookNote,
            notes = newNotes,
            chefHeatingType = patch.chefHeatingType ?: r.chefHeatingType,
            chefTemperature = patch.chefTemperature ?: r.chefTemperature,
            chefTiming = patch.chefTiming ?: r.chefTiming,
            status = patch.suggestedStatus?.ifBlank { null } ?: r.status,
            updatedAt = System.currentTimeMillis()
        )

        val updatedIngredients = current.ingredients.map { ing -> ing.copy() }.toMutableList()

        patch.ingredientAmounts?.forEach { ingPatch ->
            val patchName = ingPatch.name.trim()
            if (patchName.isNotBlank()) {
                val matchIdx = updatedIngredients.indexOfFirst {
                    it.name.contains(patchName, ignoreCase = true) || patchName.contains(it.name, ignoreCase = true)
                }
                if (matchIdx != -1) {
                    val oldIng = updatedIngredients[matchIdx]
                    val parsed = com.aetnox.cooking.domain.parser.RecipeImportParser.parseAmountAndUnit(ingPatch.newAmount, baseAmount = oldIng.amount)
                    val newAmount = if (parsed.amount > 0.0) parsed.amount else oldIng.amount
                    val newUnit = parsed.unit?.ifBlank { null } ?: oldIng.unit
                    val newSelectedUnit = parsed.unit?.ifBlank { null } ?: oldIng.selectedUnit

                    val summaryLower = (patch.changeSummary ?: "").lowercase()
                    val patchAmountLower = ingPatch.newAmount.lowercase()
                    val shouldClearNote = summaryLower.contains("очистил") || summaryLower.contains("убрал описание") ||
                            summaryLower.contains("без описания") || patchAmountLower.contains("очисти")

                    val finalNote = if (shouldClearNote) ""
                                    else if (parsed.extraNote.isNullOrBlank() || parsed.extraNote.lowercase().contains("меньше") || parsed.extraNote.lowercase().contains("больше")) oldIng.note
                                    else listOfNotNull(oldIng.note.ifBlank { null }, parsed.extraNote).joinToString("; ")

                    updatedIngredients[matchIdx] = oldIng.copy(
                        amount = newAmount,
                        unit = newUnit,
                        selectedUnit = newSelectedUnit,
                        note = finalNote
                    )
                }
            }
        }

        recipeDao.saveFullRecipe(
            recipe = updatedRecipe,
            ingredients = updatedIngredients,
            steps = current.steps,
            tags = current.tags.map { it.name }
        )

        return recipeDao.getRecipeWithDetailsByIdSync(recipeId)
            ?: current.copy(recipe = updatedRecipe, ingredients = updatedIngredients)
    }

    suspend fun saveRecipesAsCollection(collectionName: String, recipeIds: List<Long>) {
        val trimmed = collectionName.trim()
        if (trimmed.isEmpty() || recipeIds.isEmpty()) return
        var tag = recipeDao.getTagByName(trimmed)
        if (tag == null) {
            val tagId = recipeDao.insertTag(com.aetnox.cooking.data.entity.TagEntity(name = trimmed))
            tag = com.aetnox.cooking.data.entity.TagEntity(id = tagId, name = trimmed)
        }
        for (rId in recipeIds) {
            recipeDao.insertRecipeTagCrossRef(com.aetnox.cooking.data.entity.RecipeTagCrossRef(recipeId = rId, tagId = tag.id))
        }
    }

    // ─── ЛОКАЛЬНЫЕ ПОДБОРКИ ───

    fun getAllLocalCollections(): Flow<List<com.aetnox.cooking.data.entity.LocalCollectionEntity>> {
        return localCollectionDao?.getAllCollections() ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }

    fun getAllLocalCollectionCrossRefs(): Flow<List<com.aetnox.cooking.data.entity.LocalCollectionRecipeCrossRef>> {
        return localCollectionDao?.getAllCrossRefs() ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }

    suspend fun getLocalCollectionById(id: String): com.aetnox.cooking.data.entity.LocalCollectionEntity? {
        return localCollectionDao?.getCollectionById(id)
    }

    suspend fun getRecipeIdsForLocalCollection(collectionId: String): List<String> {
        return localCollectionDao?.getRecipeIdsForCollection(collectionId) ?: emptyList()
    }

    suspend fun saveLocalCollection(
        collection: com.aetnox.cooking.data.entity.LocalCollectionEntity,
        recipeIds: List<String>
    ) {
        localCollectionDao?.saveCollectionWithRecipes(collection, recipeIds)
    }

    suspend fun toggleRecipeInCollection(collectionId: String, recipeId: String, add: Boolean) {
        val targetGlobalId = if (recipeId.all { it.isDigit() }) {
            recipeId.toLongOrNull()?.let { id -> recipeDao.getRecipeWithDetailsByIdSync(id)?.recipe?.recipeId } ?: recipeId
        } else {
            recipeId
        }
        val currentIds = getRecipeIdsForLocalCollection(collectionId).toMutableList()
        if (add) {
            if (!currentIds.contains(targetGlobalId)) currentIds.add(targetGlobalId)
        } else {
            currentIds.remove(targetGlobalId)
            recipeId.toLongOrNull()?.let { numericId ->
                recipeDao.getRecipeWithDetailsByIdSync(numericId)?.recipe?.recipeId?.let { globalId ->
                    currentIds.remove(globalId)
                }
            }
        }
        val col = getLocalCollectionById(collectionId)
        if (col != null) {
            saveLocalCollection(col, currentIds)
        }
    }

    suspend fun deleteCollection(collectionId: String): Result<Unit> {
        val col = localCollectionDao?.getCollectionById(collectionId)
        if (col != null && col.isCloud) {
            val serverId = col.slug.ifBlank { col.accessCode?.ifBlank { null } } ?: col.collectionId
            deleteCloudCollection(serverId)
        }
        localCollectionDao?.deleteCollection(collectionId)
        return Result.success(Unit)
    }

    suspend fun deleteLocalCollection(collectionId: String) {
        deleteCollection(collectionId)
    }

    // ─── СЕТЕВЫЕ ВЫЗОВЫ СОЦ-СЛОЯ V4 ───

    suspend fun getAuthorProfile(slug: String): Result<com.aetnox.cooking.data.remote.model.AuthorProfileResponse> {
        return backendRepo?.getAuthorProfile(slug) ?: Result.failure(IllegalStateException("Бэкенд не инициализирован"))
    }

    suspend fun getPublicCollection(slug: String, collectionSlug: String, code: String? = null): Result<com.aetnox.cooking.data.remote.model.CollectionDetailResponse> {
        return backendRepo?.getPublicCollection(slug, collectionSlug, code) ?: Result.failure(IllegalStateException("Бэкенд не инициализирован"))
    }

    suspend fun listMyCollections(): Result<com.aetnox.cooking.data.remote.model.CollectionsListResponse> {
        return backendRepo?.listMyCollections() ?: Result.failure(IllegalStateException("Бэкенд не инициализирован"))
    }

    suspend fun saveCollection(request: com.aetnox.cooking.data.remote.model.CollectionSaveRequest): Result<com.aetnox.cooking.data.remote.model.CollectionSaveResponse> {
        return backendRepo?.saveCollection(request) ?: Result.failure(IllegalStateException("Бэкенд не инициализирован"))
    }

    suspend fun getCollectionDetail(collectionId: String, code: String? = null): Result<com.aetnox.cooking.data.remote.model.CollectionDetailResponse> {
        return backendRepo?.getCollectionDetail(collectionId, code) ?: Result.failure(IllegalStateException("Бэкенд не инициализирован"))
    }

    suspend fun deleteCloudCollection(collectionId: String): Result<com.aetnox.cooking.data.remote.model.SuccessResponse> {
        return backendRepo?.deleteCollection(collectionId) ?: Result.failure(IllegalStateException("Бэкенд не инициализирован"))
    }

    suspend fun getCollectionByAccessCode(code: String): Result<com.aetnox.cooking.data.remote.model.CollectionDetailResponse> {
        return backendRepo?.getCollectionByAccessCode(code) ?: Result.failure(IllegalStateException("Бэкенд не инициализирован"))
    }

    suspend fun getCloudRecipe(recipeId: String): Result<com.aetnox.cooking.data.remote.model.CloudRecipeResponse> {
        return backendRepo?.getCloudRecipe(recipeId) ?: Result.failure(IllegalStateException("Бэкенд не инициализирован"))
    }

    suspend fun ensureRecipeUploadedToCloud(item: RecipeWithDetails, isPublic: Boolean = true): String {
        val existingCloudId = item.recipe.cloudId?.ifBlank { null }
        if (!existingCloudId.isNullOrBlank()) {
            AppLogger.d("CloudUpload", "ensureRecipeUploadedToCloud: already in cloud '${item.recipe.title}' -> $existingCloudId")
            return existingCloudId
        }
        val recipeIdToUse = item.recipe.cloudId?.takeIf { it.isNotBlank() } ?: item.recipe.recipeId
        AppLogger.i("CloudUpload", "ensureRecipeUploadedToCloud: uploading '${item.recipe.title}' (localId=${item.recipe.id}, targetId=$recipeIdToUse, isPublic=$isPublic)")
        val jsonStr = exportSingleRecipeJson(item.recipe.id)
        val uploadRes = backendRepo?.uploadRecipe(
            recipeId = recipeIdToUse,
            payloadJson = jsonStr,
            isPublic = isPublic
        ) ?: Result.failure(IllegalStateException("Бэкенд не инициализирован"))

        val resp = uploadRes.getOrElse { err ->
            AppLogger.e("CloudUpload", "ensureRecipeUploadedToCloud failed for '${item.recipe.title}' (id=${item.recipe.id})", err)
            throw err
        }
        updateRecipeCloudInfo(item.recipe.id, resp.recipeId, resp.accessCode)
        AppLogger.i("CloudUpload", "ensureRecipeUploadedToCloud ok '${item.recipe.title}' -> cloudId=${resp.recipeId}")
        return resp.recipeId
    }

    data class CloudRatingState(
        val ratingAvg: Double,
        val ratingCount: Int,
        val myRating: Int?
    )

    private val _cloudRatings = MutableStateFlow<Map<String, CloudRatingState>>(emptyMap())
    val cloudRatings: StateFlow<Map<String, CloudRatingState>> = _cloudRatings.asStateFlow()

    fun updateRatingCache(recipeId: String, ratingAvg: Double, ratingCount: Int, myRating: Int?) {
        _cloudRatings.update { it + (recipeId to CloudRatingState(ratingAvg, ratingCount, myRating)) }
    }

    fun getCachedRating(recipeId: String): CloudRatingState? = _cloudRatings.value[recipeId]

    suspend fun rateRecipe(recipeId: String, score: Int): Result<com.aetnox.cooking.data.remote.model.RateRecipeResponse> {
        val res = backendRepo?.rateRecipe(recipeId, score) ?: Result.failure(IllegalStateException("Бэкенд не инициализирован"))
        res.onSuccess { resp ->
            updateRatingCache(recipeId, resp.ratingAvg, resp.ratingCount, resp.myRating)
            val local = getRecipeByAnyId(recipeId)
            if (local != null && resp.myRating != null) {
                recipeDao.updateRecipe(local.recipe.copy(rating = resp.myRating, updatedAt = System.currentTimeMillis()))
            }
        }
        return res
    }

    suspend fun removeRecipeRating(recipeId: String): Result<com.aetnox.cooking.data.remote.model.RateRecipeResponse> {
        val res = backendRepo?.removeRecipeRating(recipeId) ?: Result.failure(IllegalStateException("Бэкенд не инициализирован"))
        res.onSuccess { resp ->
            updateRatingCache(recipeId, resp.ratingAvg, resp.ratingCount, resp.myRating)
            val local = getRecipeByAnyId(recipeId)
            if (local != null) {
                recipeDao.updateRecipe(local.recipe.copy(rating = 0, updatedAt = System.currentTimeMillis()))
            }
        }
        return res
    }

    suspend fun getAuthors(page: Int = 0, limit: Int = 20, query: String? = null): Result<com.aetnox.cooking.data.remote.model.AuthorsResponse> {
        return backendRepo?.getAuthors(page, limit, query) ?: Result.failure(IllegalStateException("Бэкенд не инициализирован"))
    }

    suspend fun getPublicCollections(page: Int = 0, limit: Int = 20, query: String? = null): Result<com.aetnox.cooking.data.remote.model.PublicCollectionsResponse> {
        return backendRepo?.getPublicCollections(page, limit, query) ?: Result.failure(IllegalStateException("Бэкенд не инициализирован"))
    }

    suspend fun listMyRecipes(): Result<com.aetnox.cooking.data.remote.model.RecipesListResponse> {
        return backendRepo?.listMyRecipes() ?: Result.failure(IllegalStateException("Бэкенд не инициализирован"))
    }

    suspend fun listPublicRecipes(page: Int = 0, limit: Int = 20): Result<com.aetnox.cooking.data.remote.model.RecipesListResponse> {
        return backendRepo?.listPublicRecipes(page, limit) ?: Result.failure(IllegalStateException("Бэкенд не инициализирован"))
    }

    suspend fun searchCloudRecipes(
        query: String,
        page: Int = 0,
        forceAiTranslation: Boolean = false
    ): Result<com.aetnox.cooking.data.remote.model.RecipeSearchResponse> {
        return backendRepo?.searchCloudRecipes(query, page, forceAiTranslation = forceAiTranslation)
            ?: Result.failure(IllegalStateException("Бэкенд не инициализирован"))
    }

    suspend fun getRecipeByAccessCode(code: String): Result<com.aetnox.cooking.data.remote.model.CloudRecipeByCodeResponse> {
        return backendRepo?.getRecipeByAccessCode(code) ?: Result.failure(IllegalStateException("Бэкенд не инициализирован"))
    }

    suspend fun changeRecipeVisibility(recipeId: String, isPublic: Boolean): Result<com.aetnox.cooking.data.remote.model.SuccessResponse> {
        val res = backendRepo?.changeRecipeVisibility(recipeId, isPublic) ?: Result.failure(IllegalStateException("Бэкенд не инициализирован"))
        res.onFailure { err ->
            if (err is com.aetnox.cooking.data.remote.ApiException && err.httpCode == 404) {
                handleRecipe404(recipeId)
            }
        }
        return res
    }

    suspend fun deleteCloudRecipe(recipeId: String): Result<com.aetnox.cooking.data.remote.model.SuccessResponse> {
        val res = backendRepo?.deleteCloudRecipe(recipeId) ?: Result.failure(IllegalStateException("Бэкенд не инициализирован"))
        if (res.isSuccess || (res.exceptionOrNull() as? com.aetnox.cooking.data.remote.ApiException)?.httpCode == 404) {
            handleRecipe404(recipeId)
        }
        return res
    }

    suspend fun handleRecipe404(recipeIdOrCloudId: String) {
        val local = getRecipeByAnyId(recipeIdOrCloudId)
        if (local != null) {
            recipeDao.updateCloudInfo(local.recipe.id, null, null)
        }
    }

    suspend fun handleCollection404(collectionId: String) {
        val col = localCollectionDao?.getCollectionById(collectionId)
        if (col != null) {
            val updated = col.copy(
                isCloud = false,
                isPublic = false,
                accessCode = null,
                slug = ""
            )
            localCollectionDao.insertCollection(updated)
        }
    }

    suspend fun reconcileMyCloudRecipes(serverCloudIds: Set<String>) {
        val all = recipeDao.getAllRecipesWithDetailsSync()
        for (item in all) {
            val cId = item.recipe.cloudId
            if (!cId.isNullOrBlank() && !serverCloudIds.contains(cId)) {
                recipeDao.updateCloudInfo(item.recipe.id, null, null)
            }
        }
    }

    suspend fun reconcileMyCloudCollections(serverCollectionIds: Set<String>) {
        val allCols = localCollectionDao?.getAllCollectionsSync().orEmpty()
        for (col in allCols) {
            if (col.isCloud) {
                val idToCheck = col.slug.ifBlank { col.accessCode?.ifBlank { null } } ?: col.collectionId
                if (!serverCollectionIds.contains(idToCheck) && !serverCollectionIds.contains(col.collectionId)) {
                    localCollectionDao?.insertCollection(
                        col.copy(isCloud = false, isPublic = false, accessCode = null, slug = "")
                    )
                }
            }
        }
    }

    suspend fun unpublishCollectionFromServer(collectionId: String): Result<Unit> {
        val col = localCollectionDao?.getCollectionById(collectionId)
        val serverId = if (col?.isCloud == true) col.collectionId else collectionId
        val res = deleteCloudCollection(serverId)
        if (res.isSuccess || (res.exceptionOrNull() as? com.aetnox.cooking.data.remote.ApiException)?.httpCode == 404) {
            if (col != null) {
                localCollectionDao?.insertCollection(
                    col.copy(isCloud = false, isPublic = false, accessCode = null, slug = "")
                )
            }
            return Result.success(Unit)
        }
        return Result.failure(res.exceptionOrNull() ?: Exception("Не удалось удалить подборку с сервера"))
    }

    suspend fun publishCollectionToCloud(
        collectionId: String,
        isPublic: Boolean
    ): Result<com.aetnox.cooking.data.remote.model.CollectionSaveResponse> {
        val col = localCollectionDao?.getCollectionById(collectionId)
            ?: return Result.failure(IllegalStateException("Подборка не найдена в базе"))

        val recipeIds = getRecipeIdsForLocalCollection(collectionId)
        val cloudIds = mutableListOf<String>()

        for (rId in recipeIds) {
            val fullRecipe = getRecipeByAnyId(rId)
                ?: return Result.failure(IllegalStateException("Рецепт $rId не найден в локальной базе"))

            val existingCId = fullRecipe.recipe.cloudId?.ifBlank { null }
            if (existingCId != null) {
                cloudIds.add(existingCId)
            } else {
                val uploadResult = runCatching {
                    ensureRecipeUploadedToCloud(fullRecipe, isPublic)
                }
                if (uploadResult.isFailure) {
                    val ex = uploadResult.exceptionOrNull() ?: Exception("Не удалось выгрузить рецепт ${fullRecipe.recipe.title}")
                    return Result.failure(ex)
                }
                cloudIds.add(uploadResult.getOrThrow())
            }
        }

        val targetServerCollectionId = if (col.isCloud) col.collectionId else null
        val req = com.aetnox.cooking.data.remote.model.CollectionSaveRequest(
            collectionId = targetServerCollectionId,
            title = col.title,
            description = col.description,
            slug = col.slug.ifBlank { null },
            isPublic = isPublic,
            recipes = cloudIds
        )

        val saveRes = saveCollection(req)
        saveRes.onSuccess { resp ->
            if (resp.collectionId != col.collectionId) {
                localCollectionDao?.deleteCollection(col.collectionId)
            }
            val updated = col.copy(
                collectionId = resp.collectionId,
                isCloud = true,
                isPublic = isPublic,
                slug = resp.slug,
                accessCode = resp.accessCode
            )
            localCollectionDao?.saveCollectionWithRecipes(updated, recipeIds)
        }
        return saveRes
    }

    suspend fun changeCollectionVisibility(collectionId: String, isPublic: Boolean): Result<Unit> {
        val col = localCollectionDao?.getCollectionById(collectionId)
        val serverId = if (col?.isCloud == true) col.collectionId else collectionId
        val req = com.aetnox.cooking.data.remote.model.CollectionSaveRequest(
            collectionId = serverId,
            isPublic = isPublic
        )
        val res = saveCollection(req)
        return if (res.isSuccess) {
            if (col != null) {
                localCollectionDao?.insertCollection(col.copy(isPublic = isPublic))
            }
            Result.success(Unit)
        } else {
            val err = res.exceptionOrNull()
            if (err is com.aetnox.cooking.data.remote.ApiException && err.httpCode == 404) {
                handleCollection404(collectionId)
            }
            Result.failure(err ?: Exception("Failed to change visibility"))
        }
    }
}

