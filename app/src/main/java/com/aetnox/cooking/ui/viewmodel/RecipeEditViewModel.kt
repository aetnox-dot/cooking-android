package com.aetnox.cooking.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aetnox.cooking.data.entity.IngredientEntity
import com.aetnox.cooking.data.entity.RecipeEntity
import com.aetnox.cooking.data.entity.StepEntity
import com.aetnox.cooking.data.remote.ApiException
import com.aetnox.cooking.data.remote.BackendRepository
import com.aetnox.cooking.data.remote.model.ApiErrorCodes
import com.aetnox.cooking.data.remote.model.toParsedRecipe
import com.aetnox.cooking.data.repository.RecipeRepository
import com.aetnox.cooking.ui.util.AppLocaleManager
import com.aetnox.cooking.domain.ai.GeminiApiService
import com.aetnox.cooking.domain.converter.UnitConverter
import com.aetnox.cooking.domain.parser.ParsedRecipe
import com.aetnox.cooking.domain.parser.RecipeImportParser
import com.aetnox.cooking.domain.parser.StepTokenParser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class IngredientUiItem(
    val id: Long = 0,
    val refId: Int = 1,
    val name: String = "",
    val amountStr: String = "",
    val unit: String = AppLocaleManager.tr("г", "g"),
    val selectedUnit: String = AppLocaleManager.tr("г", "g"),
    val note: String = "",
    val groupName: String = ""
)

data class StepUiItem(
    val id: Long = 0,
    val stepNumber: Int = 1,
    val instructionText: String = "",
    val cursorIndex: Int = 0,
    val imageUris: List<String> = emptyList()
)

data class RecipeEditUiState(
    val recipeId: Long = 0,
    val isQuickDraft: Boolean = false,
    val title: String = "",
    val description: String = "",
    val prepTimeMinutesStr: String = "",
    val cookTimeMinutesStr: String = "",
    val servingsEnabled: Boolean = true,
    val baseServingsStr: String = "4",
    val yieldUnit: String = AppLocaleManager.tr("порций", "servings"),
    val status: String = RecipeEntity.STATUS_PLANNED,
    val isFavorite: Boolean = false,
    val rating: Int = 0,
    val postCookNote: String = "",
    val chefHeatingType: String = "",
    val chefTemperature: String = "",
    val chefTiming: String = "",
    val chefReadinessSign: String = "",
    val notes: String = "",
    val rawNotes: String = "",
    val sourceUrl: String = "",
    val imageUris: List<String> = emptyList(),
    val showNutrition: Boolean = false,
    val caloriesStr: String = "",
    val proteinStr: String = "",
    val fatStr: String = "",
    val carbsStr: String = "",
    val ingredients: List<IngredientUiItem> = listOf(IngredientUiItem()),
    val steps: List<StepUiItem> = listOf(StepUiItem(stepNumber = 1)),
    val tags: List<String> = emptyList(),
    val availableTags: List<String> = emptyList(),
    val isSaving: Boolean = false,
    val isLoaded: Boolean = false,
    val aiFillAnimationTrigger: Long = 0L
)

class RecipeEditViewModel(
    private val repository: RecipeRepository,
    private val recipeIdToEdit: Long?
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecipeEditUiState())
    val uiState: StateFlow<RecipeEditUiState> = _uiState.asStateFlow()

    // Оригинальная сущность редактируемого рецепта: источник служебных полей
    // (глобальный recipeId, облачные связи, корзина, createdAt, хеши синка),
    // которые редактор не показывает и не должен терять при сохранении.
    private var originalRecipe: RecipeEntity? = null

    init {
        viewModelScope.launch {
            repository.allTags.collect { dbTags ->
                val names = dbTags.map { it.name }
                _uiState.value = _uiState.value.copy(availableTags = names)
            }
        }
        if (recipeIdToEdit != null && recipeIdToEdit > 0) {
            loadRecipe(recipeIdToEdit)
        } else {
            _uiState.value = _uiState.value.copy(isLoaded = true)
        }
    }

    private fun loadRecipe(id: Long) {
        viewModelScope.launch {
            val item = repository.getRecipeByIdSync(id)
            if (item != null) {
                originalRecipe = item.recipe
                val r = item.recipe
                val usedRefIds = mutableSetOf<Int>()
                var nextRefId = (item.ingredients.maxOfOrNull { it.refId } ?: 0).coerceAtLeast(0)
                val ingUi = item.ingredients.map { ing ->
                    val assignedRefId = if (ing.refId > 0 && usedRefIds.add(ing.refId)) {
                        ing.refId
                    } else {
                        do {
                            nextRefId++
                        } while (!usedRefIds.add(nextRefId))
                        nextRefId
                    }
                    IngredientUiItem(
                        id = ing.id,
                        refId = assignedRefId,
                        name = ing.name,
                        amountStr = if (ing.amount > 0) UnitConverter.formatAmount(ing.amount, ing.unit) else "",
                        unit = ing.unit,
                        selectedUnit = ing.selectedUnit,
                        note = ing.note,
                        groupName = ing.groupName
                    )
                }
                val stepUi = item.steps.sortedBy { it.stepNumber }.map { s ->
                    val stepImages = try {
                        kotlinx.serialization.json.Json.decodeFromString<List<String>>(s.imageUrisJson)
                    } catch (_: Exception) {
                        emptyList()
                    }
                    StepUiItem(
                        id = s.id,
                        stepNumber = s.stepNumber,
                        instructionText = s.instructionText,
                        imageUris = stepImages
                    )
                }
                val imageList = try {
                    kotlinx.serialization.json.Json.decodeFromString<List<String>>(r.imageUrisJson)
                } catch (e: Exception) {
                    emptyList()
                }

                _uiState.value = RecipeEditUiState(
                    recipeId = r.id,
                    isQuickDraft = r.rawNotes.isNotBlank() && r.title.isBlank(),
                    title = r.title,
                    description = r.description,
                    prepTimeMinutesStr = if (r.prepTimeMinutes > 0) r.prepTimeMinutes.toString() else "",
                    cookTimeMinutesStr = if (r.cookTimeMinutes > 0) r.cookTimeMinutes.toString() else "",
                    servingsEnabled = r.servingsEnabled,
                    baseServingsStr = UnitConverter.formatAmount(r.baseServings, AppLocaleManager.tr("шт", "pcs")),
                    yieldUnit = r.yieldUnit,
                    status = r.status,
                    isFavorite = r.isFavorite,
                    rating = r.rating,
                    postCookNote = r.postCookNote,
                    chefHeatingType = r.chefHeatingType,
                    chefTemperature = r.chefTemperature,
                    chefTiming = r.chefTiming,
                    chefReadinessSign = r.chefReadinessSign,
                    notes = r.notes,
                    rawNotes = r.rawNotes,
                    sourceUrl = r.sourceUrl,
                    imageUris = imageList,
                    showNutrition = r.calories != null || r.protein != null || r.fat != null || r.carbs != null,
                    caloriesStr = r.calories?.toString() ?: "",
                    proteinStr = r.protein?.toString() ?: "",
                    fatStr = r.fat?.toString() ?: "",
                    carbsStr = r.carbs?.toString() ?: "",
                    ingredients = ingUi.ifEmpty { listOf(IngredientUiItem()) },
                    steps = stepUi.ifEmpty { listOf(StepUiItem(stepNumber = 1)) },
                    tags = item.tags.map { it.name },
                    isLoaded = true
                )
            } else {
                _uiState.value = _uiState.value.copy(isLoaded = true)
            }
        }
    }

    fun setQuickDraftMode(isDraft: Boolean) {
        _uiState.value = _uiState.value.copy(isQuickDraft = isDraft)
    }

    fun updateTitle(title: String) {
        _uiState.value = _uiState.value.copy(title = title)
    }

    fun updateDescription(description: String) {
        _uiState.value = _uiState.value.copy(description = description)
    }

    fun updatePrepTime(timeStr: String) {
        _uiState.value = _uiState.value.copy(prepTimeMinutesStr = timeStr)
    }

    fun updateCookTime(timeStr: String) {
        _uiState.value = _uiState.value.copy(cookTimeMinutesStr = timeStr)
    }

    fun updateServingsEnabled(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(servingsEnabled = enabled)
    }

    fun updateBaseServings(servingsStr: String) {
        _uiState.value = _uiState.value.copy(baseServingsStr = servingsStr)
    }

    fun updateYieldUnit(unit: String) {
        _uiState.value = _uiState.value.copy(yieldUnit = unit)
    }

    fun updateFavorite(isFav: Boolean) {
        _uiState.value = _uiState.value.copy(isFavorite = isFav)
    }

    fun updateRating(r: Int) {
        _uiState.value = _uiState.value.copy(rating = r)
    }

    fun updateNotes(notes: String) {
        _uiState.value = _uiState.value.copy(notes = notes)
    }

    fun updateRawNotes(rawNotes: String) {
        _uiState.value = _uiState.value.copy(rawNotes = rawNotes)
    }

    fun updateSourceUrl(url: String) {
        _uiState.value = _uiState.value.copy(sourceUrl = url)
    }

    fun updateChefHeatingType(str: String) { _uiState.value = _uiState.value.copy(chefHeatingType = str) }
    fun updateChefTemperature(str: String) { _uiState.value = _uiState.value.copy(chefTemperature = str) }
    fun updateChefTiming(str: String) { _uiState.value = _uiState.value.copy(chefTiming = str) }
    fun updateChefReadinessSign(str: String) { _uiState.value = _uiState.value.copy(chefReadinessSign = str) }

    fun populateFromParsedRecipe(parsed: ParsedRecipe) {
        val r = parsed.recipe
        val ingUi = parsed.ingredients.map { ing ->
            IngredientUiItem(
                id = 0,
                name = ing.name,
                amountStr = if (ing.amount > 0) UnitConverter.formatAmount(ing.amount, ing.unit) else "",
                unit = ing.unit,
                selectedUnit = ing.selectedUnit,
                note = ing.note,
                groupName = ing.groupName
            )
        }
        val stepUi = parsed.steps.mapIndexed { idx, st ->
            StepUiItem(
                id = 0,
                stepNumber = idx + 1,
                instructionText = st.instructionText,
                imageUris = emptyList()
            )
        }
        _uiState.value = _uiState.value.copy(
            isQuickDraft = false,
            rawNotes = "",
            title = r.title,
            description = r.description.ifBlank { _uiState.value.description },
            prepTimeMinutesStr = if (r.prepTimeMinutes > 0) r.prepTimeMinutes.toString() else "",
            cookTimeMinutesStr = if (r.cookTimeMinutes > 0) r.cookTimeMinutes.toString() else "",
            baseServingsStr = if (r.baseServings > 0) UnitConverter.formatAmount(r.baseServings, AppLocaleManager.tr("порций", "servings")) else "4",
            yieldUnit = r.yieldUnit.ifBlank { AppLocaleManager.tr("порций", "servings") },
            chefHeatingType = r.chefHeatingType,
            chefTemperature = r.chefTemperature,
            chefTiming = r.chefTiming,
            chefReadinessSign = r.chefReadinessSign,
            notes = r.notes,
            caloriesStr = r.calories?.let { UnitConverter.formatAmount(it, "") } ?: "",
            proteinStr = r.protein?.let { UnitConverter.formatAmount(it, "") } ?: "",
            fatStr = r.fat?.let { UnitConverter.formatAmount(it, "") } ?: "",
            carbsStr = r.carbs?.let { UnitConverter.formatAmount(it, "") } ?: "",
            ingredients = ingUi.ifEmpty { listOf(IngredientUiItem()) },
            steps = stepUi.ifEmpty { listOf(StepUiItem(stepNumber = 1)) },
            tags = parsed.tags,
            aiFillAnimationTrigger = System.currentTimeMillis()
        )
    }

    fun generateWithGemini(
        context: Context,
        prompt: String,
        imageUriStr: String?,
        onConnected: () -> Unit = {},
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val hasPersonalKey = com.aetnox.cooking.domain.ai.GeminiSettingsManager.getSettings(context).apiKey.isNotBlank()
                val (canUse, reason) = com.aetnox.cooking.data.remote.AppStartupManager.ensureNetworkAiReady(
                    context = context,
                    allowPersonalGeminiFallback = hasPersonalKey
                )
                if (!canUse) {
                    onError(reason)
                    return@launch
                }

                onConnected()
                var backendErr: Throwable? = null
                if (com.aetnox.cooking.data.remote.AppStartupManager.isBackendAiAvailable()) {
                    val repo = BackendRepository(context.applicationContext)
                    val backendResult = if (!imageUriStr.isNullOrBlank()) {
                        val imageData = GeminiApiService.readImageBase64(context, imageUriStr)
                        if (imageData != null) {
                            repo.parseRecipeFromImage(imageData.first, imageData.second)
                        } else {
                            repo.parseRecipeFromText(prompt)
                        }
                    } else {
                        repo.parseRecipeFromText(prompt)
                    }

                    if (backendResult.isSuccess) {
                        val parsed = backendResult.getOrThrow().recipe.toParsedRecipe()
                        populateFromParsedRecipe(parsed)
                        onSuccess()
                        return@launch
                    }

                    backendErr = backendResult.exceptionOrNull()
                    if (backendErr is ApiException) {
                        if (backendErr.errorCode == ApiErrorCodes.PHOTO_QUOTA_EXCEEDED) {
                            onError(AppLocaleManager.tr("Месячный лимит фото-сканирования исчерпан. Лимит обновится 1-го числа или перейдите на старший тариф.", "Monthly photo scan limit reached. Limit resets on the 1st or upgrade your plan."))
                            return@launch
                        }
                        if (backendErr.errorCode == ApiErrorCodes.QUOTA_EXCEEDED ||
                            backendErr.errorCode == ApiErrorCodes.PHOTO_RESTRICTED ||
                            backendErr.errorCode == ApiErrorCodes.FREE_TIER_QUARANTINE ||
                            backendErr.errorCode == ApiErrorCodes.ACCOUNT_BANNED
                        ) {
                            onError(backendErr.message ?: AppLocaleManager.tr("Ошибка лимитов бэкенда", "Backend quota error"))
                            return@launch
                        }
                    }
                }

                if (!hasPersonalKey && backendErr != null) {
                    onError(com.aetnox.cooking.data.remote.NetworkDiagnostics.formatErrorMessage(context, backendErr))
                    return@launch
                }

                // Fallback to direct Gemini API call
                val parsed = GeminiApiService.generateRecipe(
                    context = context,
                    promptInput = prompt,
                    imageUriStr = imageUriStr
                )
                populateFromParsedRecipe(parsed)
                onSuccess()
            } catch (e: Exception) {
                onError(com.aetnox.cooking.data.remote.NetworkDiagnostics.formatErrorMessage(context, e))
            }
        }
    }

    fun toggleNutritionBlock() {
        _uiState.value = _uiState.value.copy(showNutrition = !_uiState.value.showNutrition)
    }

    fun updateCalories(str: String) { _uiState.value = _uiState.value.copy(caloriesStr = str) }
    fun updateProtein(str: String) { _uiState.value = _uiState.value.copy(proteinStr = str) }
    fun updateFat(str: String) { _uiState.value = _uiState.value.copy(fatStr = str) }
    fun updateCarbs(str: String) { _uiState.value = _uiState.value.copy(carbsStr = str) }

    fun addImageUri(uriStr: String) {
        val current = _uiState.value.imageUris
        if (!current.contains(uriStr)) {
            _uiState.value = _uiState.value.copy(imageUris = current + uriStr)
        }
    }

    fun removeImageUri(uriStr: String) {
        _uiState.value = _uiState.value.copy(imageUris = _uiState.value.imageUris - uriStr)
    }

    // Ingredient management
    fun addIngredient(groupName: String = "") {
        val current = _uiState.value.ingredients
        val nextRefId = (current.maxOfOrNull { it.refId } ?: 0) + 1
        _uiState.value = _uiState.value.copy(
            ingredients = current + IngredientUiItem(refId = nextRefId, groupName = groupName)
        )
    }

    fun updateGroupName(oldName: String, newName: String) {
        val current = _uiState.value.ingredients.map { ing ->
            if (ing.groupName.trim() == oldName.trim()) ing.copy(groupName = newName.trim()) else ing
        }
        _uiState.value = _uiState.value.copy(ingredients = current)
    }

    fun removeIngredientGroup(groupName: String) {
        val toRemove = _uiState.value.ingredients.filter { it.groupName.trim() == groupName.trim() }
        val updatedSteps = stripRemovedIngredientsFromSteps(_uiState.value.steps, toRemove)
        val remaining = _uiState.value.ingredients.filterNot { ing ->
            ing.groupName.trim() == groupName.trim()
        }
        _uiState.value = _uiState.value.copy(
            ingredients = if (remaining.isEmpty()) listOf(IngredientUiItem(refId = 1)) else remaining,
            steps = updatedSteps
        )
    }

    fun updateIngredient(index: Int, item: IngredientUiItem) {
        val current = _uiState.value.ingredients.toMutableList()
        if (index in current.indices) {
            current[index] = item
            _uiState.value = _uiState.value.copy(ingredients = current)
        }
    }

    fun removeIngredient(index: Int) {
        val current = _uiState.value.ingredients.toMutableList()
        if (current.size > 1 && index in current.indices) {
            val removed = current.removeAt(index)
            val updatedSteps = stripRemovedIngredientsFromSteps(_uiState.value.steps, listOf(removed))
            _uiState.value = _uiState.value.copy(ingredients = current, steps = updatedSteps)
        }
    }

    private fun stripRemovedIngredientsFromSteps(
        steps: List<StepUiItem>,
        removed: List<IngredientUiItem>
    ): List<StepUiItem> {
        if (removed.isEmpty()) return steps
        return steps.map { step ->
            var text = step.instructionText
            removed.forEach { ing ->
                val fallback = ing.name.ifBlank { "#${ing.refId}" }
                text = StepTokenParser.replaceRefTokenWithName(text, ing.refId, fallback)
            }
            step.copy(instructionText = text)
        }
    }

    fun moveIngredientUp(index: Int) {
        val current = _uiState.value.ingredients.toMutableList()
        if (index > 0 && index in current.indices) {
            val item = current.removeAt(index)
            current.add(index - 1, item)
            _uiState.value = _uiState.value.copy(ingredients = current)
        }
    }

    fun moveIngredientDown(index: Int) {
        val current = _uiState.value.ingredients.toMutableList()
        if (index in 0 until current.size - 1) {
            val item = current.removeAt(index)
            current.add(index + 1, item)
            _uiState.value = _uiState.value.copy(ingredients = current)
        }
    }

    // Step management
    fun addStep() {
        val current = _uiState.value.steps
        _uiState.value = _uiState.value.copy(
            steps = current + StepUiItem(stepNumber = current.size + 1)
        )
    }

    fun moveStepUp(index: Int) {
        val current = _uiState.value.steps.toMutableList()
        if (index > 0 && index in current.indices) {
            val item = current.removeAt(index)
            current.add(index - 1, item)
            val reindexed = current.mapIndexed { idx, s -> s.copy(stepNumber = idx + 1) }
            _uiState.value = _uiState.value.copy(steps = reindexed)
        }
    }

    fun moveStepDown(index: Int) {
        val current = _uiState.value.steps.toMutableList()
        if (index in 0 until current.size - 1) {
            val item = current.removeAt(index)
            current.add(index + 1, item)
            val reindexed = current.mapIndexed { idx, s -> s.copy(stepNumber = idx + 1) }
            _uiState.value = _uiState.value.copy(steps = reindexed)
        }
    }

    fun updateStep(index: Int, text: String, cursorIndex: Int = text.length) {
        val current = _uiState.value.steps.toMutableList()
        if (index in current.indices) {
            current[index] = current[index].copy(instructionText = text, cursorIndex = cursorIndex)
            _uiState.value = _uiState.value.copy(steps = current)
        }
    }

    fun addStepImageUri(stepIndex: Int, uriStr: String) {
        val current = _uiState.value.steps.toMutableList()
        if (stepIndex in current.indices) {
            val step = current[stepIndex]
            if (!step.imageUris.contains(uriStr)) {
                current[stepIndex] = step.copy(imageUris = step.imageUris + uriStr)
                _uiState.value = _uiState.value.copy(steps = current)
            }
        }
    }

    fun removeStepImageUri(stepIndex: Int, uriStr: String) {
        val current = _uiState.value.steps.toMutableList()
        if (stepIndex in current.indices) {
            val step = current[stepIndex]
            current[stepIndex] = step.copy(imageUris = step.imageUris - uriStr)
            _uiState.value = _uiState.value.copy(steps = current)
        }
    }

    fun insertIngredientTokenIntoStep(stepIndex: Int, refId: Int) {
        val current = _uiState.value.steps.toMutableList()
        if (stepIndex in current.indices) {
            val step = current[stepIndex]
            val (newText, newCursor) = StepTokenParser.insertRefToken(
                text = step.instructionText,
                selectionStart = step.cursorIndex,
                refId = refId
            )
            current[stepIndex] = step.copy(instructionText = newText, cursorIndex = newCursor)
            _uiState.value = _uiState.value.copy(steps = current)
        }
    }

    fun replaceAtQueryWithRefToken(stepIndex: Int, refId: Int) {
        val current = _uiState.value.steps.toMutableList()
        if (stepIndex in current.indices) {
            val step = current[stepIndex]
            val text = step.instructionText
            val cursor = step.cursorIndex.coerceIn(0, text.length)
            val beforeCursor = text.substring(0, cursor)
            val atIdx = beforeCursor.lastIndexOf('@')
            if (atIdx >= 0) {
                val tokenStr = "@[#$refId] "
                val newText = text.substring(0, atIdx) + tokenStr + text.substring(cursor)
                val newCursor = atIdx + tokenStr.length
                current[stepIndex] = step.copy(instructionText = newText, cursorIndex = newCursor)
                _uiState.value = _uiState.value.copy(steps = current)
            } else {
                insertIngredientTokenIntoStep(stepIndex, refId)
            }
        }
    }

    fun removeStep(index: Int) {
        val current = _uiState.value.steps.toMutableList()
        if (current.size > 1 && index in current.indices) {
            current.removeAt(index)
            // Re-index steps
            val reindexed = current.mapIndexed { idx, item -> item.copy(stepNumber = idx + 1) }
            _uiState.value = _uiState.value.copy(steps = reindexed)
        }
    }

    // Tags
    fun addTag(tag: String) {
        val trimmed = tag.trim()
        if (trimmed.isNotBlank() && !_uiState.value.tags.contains(trimmed)) {
            _uiState.value = _uiState.value.copy(tags = _uiState.value.tags + trimmed)
        }
    }

    fun removeTag(tag: String) {
        _uiState.value = _uiState.value.copy(tags = _uiState.value.tags - tag)
    }

    // Safe Clipboard Import Preview
    fun importFromClipboardText(clipboardText: String) {
        val parsed = RecipeImportParser.parse(clipboardText)
        val r = parsed.recipe

        val ingItems = parsed.ingredients.map { ing ->
            IngredientUiItem(
                name = ing.name,
                amountStr = if (ing.amount > 0) UnitConverter.formatAmount(ing.amount, ing.unit) else "",
                unit = ing.unit,
                selectedUnit = ing.selectedUnit,
                note = ing.note,
                groupName = ing.groupName
            )
        }

        val stepItems = parsed.steps.map { s ->
            StepUiItem(stepNumber = s.stepNumber, instructionText = s.instructionText)
        }

        _uiState.value = _uiState.value.copy(
            isQuickDraft = false,
            rawNotes = "",
            title = r.title,
            prepTimeMinutesStr = if (r.prepTimeMinutes > 0) r.prepTimeMinutes.toString() else "",
            cookTimeMinutesStr = if (r.cookTimeMinutes > 0) r.cookTimeMinutes.toString() else "",
            baseServingsStr = UnitConverter.formatAmount(r.baseServings, AppLocaleManager.tr("шт", "pcs")),
            yieldUnit = r.yieldUnit,
            notes = r.notes,
            sourceUrl = r.sourceUrl,
            showNutrition = r.calories != null || r.protein != null || r.fat != null || r.carbs != null,
            caloriesStr = r.calories?.toString() ?: "",
            proteinStr = r.protein?.toString() ?: "",
            fatStr = r.fat?.toString() ?: "",
            carbsStr = r.carbs?.toString() ?: "",
            ingredients = if (ingItems.isEmpty()) listOf(IngredientUiItem()) else ingItems,
            steps = if (stepItems.isEmpty()) listOf(StepUiItem(stepNumber = 1)) else stepItems,
            tags = (_uiState.value.tags + parsed.tags).distinct()
        )
    }

    fun saveRecipe(onSaved: (Long) -> Unit) {
        val state = _uiState.value
        _uiState.value = state.copy(isSaving = true)

        viewModelScope.launch {
            val (amount, _) = RecipeImportParser.parseSafeAmount(state.baseServingsStr)
            val servingsVal = if (amount > 0) amount else 4.0

            val prepMinutes = state.prepTimeMinutesStr.toIntOrNull() ?: 0
            val cookMinutes = state.cookTimeMinutesStr.toIntOrNull() ?: 0

            val recipeTitle = if (state.isQuickDraft) {
                state.title.ifBlank { "${AppLocaleManager.tr("Быстрая заметка", "Quick note")} ${System.currentTimeMillis() % 10000}" }
            } else {
                state.title.ifBlank { AppLocaleManager.tr("Новый рецепт", "New Recipe") }
            }

            val imagesJson = kotlinx.serialization.json.Json.encodeToString(state.imageUris)

            var recipe = RecipeEntity(
                id = state.recipeId,
                title = recipeTitle,
                description = state.description.trim(),
                prepTimeMinutes = prepMinutes,
                cookTimeMinutes = cookMinutes,
                servingsEnabled = state.servingsEnabled,
                baseServings = servingsVal,
                yieldUnit = state.yieldUnit.ifBlank { AppLocaleManager.tr("порций", "servings") },
                status = state.status,
                isFavorite = state.isFavorite,
                rating = state.rating,
                postCookNote = state.postCookNote,
                chefHeatingType = state.chefHeatingType,
                chefTemperature = state.chefTemperature,
                chefTiming = state.chefTiming,
                chefReadinessSign = state.chefReadinessSign,
                notes = state.notes,
                rawNotes = state.rawNotes,
                sourceUrl = state.sourceUrl,
                imageUrisJson = imagesJson,
                calories = state.caloriesStr.toDoubleOrNull(),
                protein = state.proteinStr.toDoubleOrNull(),
                fat = state.fatStr.toDoubleOrNull(),
                carbs = state.carbsStr.toDoubleOrNull(),
                updatedAt = System.currentTimeMillis()
            )

            // При редактировании сохраняем служебную идентичность из оригинала:
            // иначе теряется глобальный recipeId (ломаются синк и ссылки в подборках),
            // облачная связь, корзина, дата создания и хеш синка.
            originalRecipe?.takeIf { state.recipeId > 0 }?.let { original ->
                recipe = recipe.copy(
                    recipeId = original.recipeId,
                    cloudId = original.cloudId,
                    cloudAccessCode = original.cloudAccessCode,
                    isInCart = original.isInCart,
                    createdAt = original.createdAt,
                    lastSyncedHash = original.lastSyncedHash
                )
            }

            val ingredients = state.ingredients.mapIndexed { idx, item ->
                val (ingAmount, extraNote) = RecipeImportParser.parseSafeAmount(item.amountStr)
                val combinedNote = listOfNotNull(
                    item.note.ifBlank { null },
                    extraNote?.ifBlank { null }
                ).joinToString("; ")

                IngredientEntity(
                    id = item.id,
                    recipeId = state.recipeId,
                    refId = item.refId,
                    name = item.name.ifBlank { "${AppLocaleManager.tr("Ингредиент", "Ingredient")} ${idx + 1}" },
                    amount = ingAmount,
                    unit = item.unit.ifBlank { AppLocaleManager.tr("г", "g") },
                    selectedUnit = item.selectedUnit.ifBlank { item.unit.ifBlank { AppLocaleManager.tr("г", "g") } },
                    note = combinedNote,
                    groupName = item.groupName,
                    orderIndex = idx
                )
            }

            val steps = state.steps.mapIndexed { idx, stepItem ->
                val stepImagesJson = kotlinx.serialization.json.Json.encodeToString(stepItem.imageUris)
                StepEntity(
                    id = stepItem.id,
                    recipeId = state.recipeId,
                    stepNumber = idx + 1,
                    instructionText = stepItem.instructionText,
                    imageUrisJson = stepImagesJson
                )
            }

            val savedId = repository.saveRecipe(recipe, ingredients, steps, state.tags)
            val isNewRecipe = state.recipeId <= 0L
            com.aetnox.cooking.domain.analytics.AnalyticsManager.trackRecipeSaved(
                isNew = isNewRecipe,
                ingredientsCount = ingredients.size,
                stepsCount = steps.size
            )
            if (!isNewRecipe) {
                com.aetnox.cooking.domain.analytics.AnalyticsManager.trackRecipeEdited(hasTitle = recipeTitle.isNotBlank())
            }
            _uiState.value = _uiState.value.copy(isSaving = false)
            onSaved(savedId)
        }
    }

    class Factory(
        private val repository: RecipeRepository,
        private val recipeIdToEdit: Long?
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return RecipeEditViewModel(repository, recipeIdToEdit) as T
        }
    }
}
