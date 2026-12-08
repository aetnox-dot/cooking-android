package com.aetnox.cooking.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aetnox.cooking.data.remote.ApiException
import com.aetnox.cooking.data.remote.BackendRepository
import com.aetnox.cooking.data.remote.SessionManager
import com.aetnox.cooking.data.remote.UserSessionData
import com.aetnox.cooking.data.repository.RecipeRepository
import com.aetnox.cooking.ui.util.AppLocaleManager
import com.aetnox.cooking.ui.util.AppLogger
import com.aetnox.cooking.domain.ai.GeminiApiService
import com.aetnox.cooking.domain.ai.GeminiSettingsManager
import com.aetnox.cooking.domain.net.DnsTester
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class BackupUiState(
    val isExporting: Boolean = false,
    val isImporting: Boolean = false,
    val isTestingGemini: Boolean = false,
    val isFetchingModels: Boolean = false,
    val isTestingDns: Boolean = false,
    val dnsTestMessage: String? = null,
    val fetchedModels: List<GeminiSettingsManager.ModelOption>? = null,
    val fetchedModelsMessage: String? = null,
    val geminiTestMessage: String? = null,
    val message: String? = null,
    val error: String? = null,

    // Account & Subscription Status
    val userSession: UserSessionData = UserSessionData(),
    val isLoadingUserStatus: Boolean = false,
    val isActivatingKey: Boolean = false,
    val keyActivationMessage: String? = null,
    val isGoogleSigningIn: Boolean = false,
    val googleSignInMessage: String? = null,
    val showDeviceLimitDialog: Boolean = false,
    val pendingGoogleAccount: com.aetnox.cooking.data.remote.GoogleSignInAccount? = null,

    // Cloud Recipe Download & Lists
    val isDownloadingCloud: Boolean = false,
    val cloudDownloadMessage: String? = null,
    val myCloudRecipes: List<com.aetnox.cooking.data.remote.model.RecipeMeta> = emptyList(),
    val isLoadingMyCloudRecipes: Boolean = false,
    val myCloudRecipesMessage: String? = null,
    val myCloudCollections: List<com.aetnox.cooking.data.remote.model.CollectionDto> = emptyList(),
    val isLoadingMyCloudCollections: Boolean = false,
    val myCloudCollectionsMessage: String? = null,
    val publicCloudRecipes: List<com.aetnox.cooking.data.remote.model.RecipeMeta> = emptyList(),
    val isLoadingPublicCloudRecipes: Boolean = false,
    val publicCloudRecipesMessage: String? = null,
    val isSearchingCloud: Boolean = false,
    val cloudSearchResults: List<com.aetnox.cooking.data.remote.model.RecipeMeta> = emptyList(),
    val cloudSearchMessage: String? = null,

    // Feedback & Account Operations
    val isSendingFeedback: Boolean = false,
    val feedbackStatusMessage: String? = null,
    val isLoggingOut: Boolean = false,
    val isUpdatingAnalytics: Boolean = false,
    val analyticsStatusMessage: String? = null,

    // Cloud Backup (v2)
    val isUploadingCloudBackup: Boolean = false,
    val isRestoringCloudBackup: Boolean = false,
    val isLoadingCloudBackupStatus: Boolean = false,
    val cloudBackupStatusMessage: String? = null,
    val cloudBackupInfo: com.aetnox.cooking.data.remote.model.CloudBackupGetResponse? = null,

    // Google Drive Backups & Selective Restore (v4)
    val driveBackups: List<com.aetnox.cooking.data.remote.drive.DriveFileItem> = emptyList(),
    val isLoadingDriveBackups: Boolean = false,
    val isDriveAuthorized: Boolean = false,
    val isUploadingDriveBackup: Boolean = false,
    val driveBackupProgressText: String? = null,
    val driveBackupProgressFraction: Float = 0f,
    val backupDiffResult: com.aetnox.cooking.data.local.BackupDiffResult? = null,
    val selectedRestoreRecipeIds: Set<String> = emptySet(),
    val selectedRestoreCollectionIds: Set<String> = emptySet(),
    val selectedRestoreAuthorSlugs: Set<String> = emptySet(),
    val restoreSettingsChecked: Boolean = false,
    val restoreCartChecked: Boolean = false,
    val isPreviewingBackup: Boolean = false,
    val previewTempFile: java.io.File? = null,
    val isRestoringSelective: Boolean = false,
    val selectiveRestoreProgressText: String? = null,
    val quotaAlert: com.aetnox.cooking.data.local.QuotaAlert? = null,
    val appSettings: com.aetnox.cooking.data.local.AppSettings = com.aetnox.cooking.data.local.AppSettings(
        themeStyle = com.aetnox.cooking.data.local.AppSettingsManager.getDefaultThemeStyle()
    ),
    val isSyncing: Boolean = false,
    val syncResultMessage: String? = null,
    val isMigratingLegacyTimers: Boolean = false,
    val legacyTimerMigrationReport: RecipeRepository.LegacyTimerMigrationReport? = null,
    val isMigratingIngredientRefs: Boolean = false
)

class BackupViewModel(private val repository: RecipeRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(BackupUiState())
    val uiState: StateFlow<BackupUiState> = _uiState.asStateFlow()

    private var observersStarted = false

    fun initSessionObserver(context: Context) {
        val appContext = context.applicationContext
        if (!observersStarted) {
            observersStarted = true
            viewModelScope.launch {
                SessionManager.getSessionFlow(appContext).collect { session ->
                    _uiState.value = _uiState.value.copy(userSession = session)
                }
            }
            viewModelScope.launch {
                com.aetnox.cooking.data.local.AppSettingsManager.getSettingsFlow(appContext).collect { settings ->
                    _uiState.value = _uiState.value.copy(appSettings = settings)
                }
            }
        }
        viewModelScope.launch {
            val isAuth = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                com.aetnox.cooking.data.remote.drive.GoogleDriveManager.isDriveAuthorized(appContext)
            }
            _uiState.value = _uiState.value.copy(isDriveAuthorized = isAuth)
            if (isAuth) {
                loadDriveBackups(appContext)
            }
        }
        refreshUserStatus(appContext)
        refreshCloudBackupStatus(appContext)
    }

    fun refreshUserStatus(context: Context, forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingUserStatus = true)
            val repo = BackendRepository(context.applicationContext)
            repo.getUserStatus(forceRefresh = forceRefresh)
            _uiState.value = _uiState.value.copy(isLoadingUserStatus = false)
        }
    }

    fun activateKey(context: Context, key: String) {
        if (key.isBlank()) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isActivatingKey = true, keyActivationMessage = null)
            val repo = BackendRepository(context.applicationContext)
            val result = repo.activateKey(key.trim())
            result.onSuccess { res ->
                repo.getUserStatus(forceRefresh = true)
                _uiState.value = _uiState.value.copy(
                    isActivatingKey = false,
                    keyActivationMessage = "✅ ${AppLocaleManager.tr("Код доступа успешно активирован!", "Access code successfully activated!")}"
                )
            }.onFailure { err ->
                val msg = if (err is ApiException) {
                    when (err.httpCode) {
                        400 -> "❌ ${AppLocaleManager.tr("Неверный формат кода доступа", "Invalid access code format")}"
                        409 -> "❌ ${AppLocaleManager.tr("Данный код доступа уже был активирован ранее", "Access code has already been activated")}"
                        else -> "❌ ${AppLocaleManager.tr("Ошибка активации:", "Activation error:")} ${err.message}"
                    }
                } else "❌ ${AppLocaleManager.tr("Ошибка сети:", "Network error:")} ${err.localizedMessage}"

                _uiState.value = _uiState.value.copy(
                    isActivatingKey = false,
                    keyActivationMessage = msg
                )
            }
        }
    }

    fun downloadCloudRecipe(context: Context, recipeId: String, onSuccess: (Long) -> Unit) {
        if (recipeId.isBlank()) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isDownloadingCloud = true, cloudDownloadMessage = null)
            val repo = BackendRepository(context.applicationContext)
            val result = repo.getCloudRecipe(recipeId.trim())
            result.onSuccess { cloudResp ->
                try {
                    val localId = repository.importSingleRecipeJson(cloudResp.payloadJson)
                    _uiState.value = _uiState.value.copy(
                        isDownloadingCloud = false,
                        cloudDownloadMessage = "✅ ${AppLocaleManager.tr("Рецепт «${cloudResp.title}» успешно скачан из облака!", "Recipe \"${cloudResp.title}\" successfully downloaded from cloud!")}"
                    )
                    onSuccess(localId)
                } catch (e: Exception) {
                    _uiState.value = _uiState.value.copy(
                        isDownloadingCloud = false,
                        cloudDownloadMessage = "❌ ${AppLocaleManager.tr("Ошибка сохранения рецепта:", "Error saving recipe:")} ${e.localizedMessage}"
                    )
                }
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isDownloadingCloud = false,
                    cloudDownloadMessage = "❌ ${AppLocaleManager.tr("Ошибка скачивания из облака:", "Cloud download error:")} ${err.localizedMessage}"
                )
            }
        }
    }

    fun downloadRecipeByAccessCode(context: Context, accessCode: String, onSuccess: (Long) -> Unit) {
        if (accessCode.isBlank()) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isDownloadingCloud = true, cloudDownloadMessage = null)
            val repo = BackendRepository(context.applicationContext)
            val result = repo.getRecipeByAccessCode(accessCode.trim())
            result.onSuccess { cloudResp ->
                try {
                    val localId = repository.importSingleRecipeJson(cloudResp.payloadJson)
                    _uiState.value = _uiState.value.copy(
                        isDownloadingCloud = false,
                        cloudDownloadMessage = "✅ ${AppLocaleManager.tr("Рецепт «${cloudResp.title}» успешно скачан по коду!", "Recipe \"${cloudResp.title}\" downloaded by code!")}"
                    )
                    onSuccess(localId)
                } catch (e: Exception) {
                    _uiState.value = _uiState.value.copy(
                        isDownloadingCloud = false,
                        cloudDownloadMessage = "❌ ${AppLocaleManager.tr("Ошибка сохранения рецепта:", "Error saving recipe:")} ${e.localizedMessage}"
                    )
                }
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isDownloadingCloud = false,
                    cloudDownloadMessage = "❌ ${err.localizedMessage}"
                )
            }
        }
    }

    fun searchCloudRecipes(context: Context, query: String) {
        if (query.trim().length < 2) {
            _uiState.value = _uiState.value.copy(cloudSearchMessage = AppLocaleManager.tr("Введите минимум 2 символа для поиска", "Enter at least 2 characters to search"))
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSearchingCloud = true, cloudSearchMessage = null)
            val repo = BackendRepository(context.applicationContext)
            val result = repo.searchCloudRecipes(query.trim())
            result.onSuccess { res ->
                val msg = if (res.results.isEmpty()) AppLocaleManager.tr("Ничего не найдено по запросу «${query.trim()}»", "Nothing found for \"${query.trim()}\"") else null
                _uiState.value = _uiState.value.copy(
                    isSearchingCloud = false,
                    cloudSearchResults = res.results,
                    cloudSearchMessage = msg
                )
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isSearchingCloud = false,
                    cloudSearchMessage = "❌ ${AppLocaleManager.tr("Ошибка поиска:", "Search error:")} ${err.localizedMessage}"
                )
            }
        }
    }

    fun loadMyCloudRecipes(context: Context) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingMyCloudRecipes = true, myCloudRecipesMessage = null)
            val repo = BackendRepository(context.applicationContext)
            val result = repo.listMyRecipes()
            result.onSuccess { res ->
                _uiState.value = _uiState.value.copy(
                    isLoadingMyCloudRecipes = false,
                    myCloudRecipes = res.recipes
                )
                val serverIds = res.recipes.map { it.recipeId }.toSet()
                repository.reconcileMyCloudRecipes(serverIds)
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isLoadingMyCloudRecipes = false,
                    myCloudRecipesMessage = "❌ ${AppLocaleManager.tr("Ошибка загрузки списка:", "List loading error:")} ${err.localizedMessage}"
                )
            }
        }
    }

    fun loadMyCloudCollections(context: Context) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingMyCloudCollections = true, myCloudCollectionsMessage = null)
            val repo = BackendRepository(context.applicationContext)
            val result = repo.listMyCollections()
            result.onSuccess { res ->
                _uiState.value = _uiState.value.copy(
                    isLoadingMyCloudCollections = false,
                    myCloudCollections = res.collections
                )
                val serverIds = res.collections.map { it.collectionId }.toSet()
                repository.reconcileMyCloudCollections(serverIds)
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isLoadingMyCloudCollections = false,
                    myCloudCollectionsMessage = "❌ ${AppLocaleManager.tr("Ошибка загрузки подборок:", "Collections loading error:")} ${err.localizedMessage}"
                )
            }
        }
    }

    fun changeRecipeVisibility(context: Context, recipeId: String, isPublic: Boolean) {
        viewModelScope.launch {
            val res = repository.changeRecipeVisibility(recipeId, isPublic)
            res.onSuccess {
                loadMyCloudRecipes(context)
                android.widget.Toast.makeText(context, AppLocaleManager.tr("Видимость рецепта изменена", "Recipe visibility changed"), android.widget.Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                android.widget.Toast.makeText(context, "❌ ${err.localizedMessage}", android.widget.Toast.LENGTH_LONG).show()
                _uiState.value = _uiState.value.copy(
                    myCloudRecipesMessage = "❌ ${err.localizedMessage}"
                )
            }
        }
    }

    fun deleteCloudRecipe(context: Context, recipeId: String) {
        deleteMyCloudRecipe(context, recipeId)
    }

    fun deleteMyCloudRecipe(context: Context, recipeId: String) {
        viewModelScope.launch {
            val res = repository.deleteCloudRecipe(recipeId)
            if (res.isSuccess || (res.exceptionOrNull() as? ApiException)?.httpCode == 404) {
                loadMyCloudRecipes(context)
                android.widget.Toast.makeText(context, AppLocaleManager.tr("Рецепт удалён из облака", "Recipe deleted from cloud"), android.widget.Toast.LENGTH_SHORT).show()
            } else {
                android.widget.Toast.makeText(context, "❌ ${res.exceptionOrNull()?.localizedMessage}", android.widget.Toast.LENGTH_LONG).show()
                _uiState.value = _uiState.value.copy(
                    myCloudRecipesMessage = "❌ ${res.exceptionOrNull()?.localizedMessage}"
                )
            }
        }
    }

    fun changeCollectionVisibility(context: Context, collectionId: String, isPublic: Boolean) {
        viewModelScope.launch {
            val res = repository.changeCollectionVisibility(collectionId, isPublic)
            res.onSuccess {
                loadMyCloudCollections(context)
                android.widget.Toast.makeText(context, AppLocaleManager.tr("Видимость подборки изменена", "Collection visibility changed"), android.widget.Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                android.widget.Toast.makeText(context, "❌ ${err.localizedMessage}", android.widget.Toast.LENGTH_LONG).show()
                _uiState.value = _uiState.value.copy(
                    myCloudCollectionsMessage = "❌ ${err.localizedMessage}"
                )
            }
        }
    }

    fun deleteMyCloudCollection(context: Context, collectionId: String) {
        viewModelScope.launch {
            val res = repository.unpublishCollectionFromServer(collectionId)
            if (res.isSuccess || (res.exceptionOrNull() as? ApiException)?.httpCode == 404) {
                loadMyCloudCollections(context)
                android.widget.Toast.makeText(context, AppLocaleManager.tr("Подборка убрана с сервера", "Collection removed from server"), android.widget.Toast.LENGTH_SHORT).show()
            } else {
                android.widget.Toast.makeText(context, "❌ ${res.exceptionOrNull()?.localizedMessage}", android.widget.Toast.LENGTH_LONG).show()
                _uiState.value = _uiState.value.copy(
                    myCloudCollectionsMessage = "❌ ${res.exceptionOrNull()?.localizedMessage}"
                )
            }
        }
    }

    fun loadPublicCloudRecipes(context: Context) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingPublicCloudRecipes = true, publicCloudRecipesMessage = null)
            val repo = BackendRepository(context.applicationContext)
            val result = repo.listPublicRecipes()
            result.onSuccess { res ->
                com.aetnox.cooking.ui.util.AppLogger.i("BackupViewModel", AppLocaleManager.tr("Публичные облачные рецепты загружены: ${res.recipes.size} шт.", "Public cloud recipes loaded: ${res.recipes.size}"))
                _uiState.value = _uiState.value.copy(
                    isLoadingPublicCloudRecipes = false,
                    publicCloudRecipes = res.recipes,
                    publicCloudRecipesMessage = if (res.recipes.isEmpty()) AppLocaleManager.tr("В облачном каталоге пока нет публичных рецептов", "No public recipes in cloud catalog yet") else null
                )
            }.onFailure { err ->
                val errorMsg = com.aetnox.cooking.data.remote.NetworkDiagnostics.formatErrorMessage(context, err)
                com.aetnox.cooking.ui.util.AppLogger.e("BackupViewModel", "Ошибка загрузки публичных облачных рецептов: $errorMsg", err)
                _uiState.value = _uiState.value.copy(
                    isLoadingPublicCloudRecipes = false,
                    publicCloudRecipesMessage = "❌ $errorMsg"
                )
            }
        }
    }

    fun uploadCloudBackup(context: Context) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isUploadingCloudBackup = true, cloudBackupStatusMessage = null)
            val result = repository.uploadCloudBackup(context)
            result.onSuccess { res ->
                _uiState.value = _uiState.value.copy(
                    isUploadingCloudBackup = false,
                    cloudBackupStatusMessage = "✅ ${AppLocaleManager.tr("Облачный бэкап выгружен! Сохранено рецептов:", "Cloud backup uploaded! Saved recipes:")} ${res.stored}"
                )
                refreshCloudBackupStatus(context)
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isUploadingCloudBackup = false,
                    cloudBackupStatusMessage = "❌ ${AppLocaleManager.tr("Ошибка выгрузки:", "Upload error:")} ${err.localizedMessage}"
                )
            }
        }
    }

    fun restoreCloudBackup(context: Context, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isRestoringCloudBackup = true, cloudBackupStatusMessage = null)
            val result = repository.restoreCloudBackup(context)
            result.onSuccess { count ->
                _uiState.value = _uiState.value.copy(
                    isRestoringCloudBackup = false,
                    cloudBackupStatusMessage = "🎉 ${AppLocaleManager.tr("База данных восстановлена из облака! Рецептов:", "Database restored from cloud! Recipes:")} $count"
                )
                onSuccess()
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isRestoringCloudBackup = false,
                    cloudBackupStatusMessage = "❌ ${AppLocaleManager.tr("Ошибка восстановления:", "Restore error:")} ${err.localizedMessage}"
                )
            }
        }
    }

    fun refreshCloudBackupStatus(context: Context) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingCloudBackupStatus = true)
            val result = repository.getCloudBackupStatus(context)
            result.onSuccess { info ->
                _uiState.value = _uiState.value.copy(
                    isLoadingCloudBackupStatus = false,
                    cloudBackupInfo = info
                )
            }.onFailure {
                _uiState.value = _uiState.value.copy(isLoadingCloudBackupStatus = false)
            }
        }
    }

    fun sendFeedback(context: Context, messageText: String) {
        if (messageText.isBlank()) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSendingFeedback = true, feedbackStatusMessage = null)
            val repo = BackendRepository(context.applicationContext)
            val result = repo.sendFeedback(messageText.trim())
            result.onSuccess {
                _uiState.value = _uiState.value.copy(
                    isSendingFeedback = false,
                    feedbackStatusMessage = "✅ ${AppLocaleManager.tr("Сообщение успешно отправлено! Спасибо за ваш отзыв.", "Message successfully sent! Thank you for your feedback.")}"
                )
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isSendingFeedback = false,
                    feedbackStatusMessage = "❌ ${AppLocaleManager.tr("Не удалось отправить сообщение:", "Failed to send message:")} ${err.localizedMessage}"
                )
            }
        }
    }

    fun signInWithGoogle(
        context: Context,
        onSuccess: (com.aetnox.cooking.data.remote.GoogleSignInAccount) -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isGoogleSigningIn = true,
                googleSignInMessage = null
            )
            val authHelper = com.aetnox.cooking.data.remote.GoogleAuthHelper(context)
            val signResult = authHelper.signInWithGoogle()

            signResult.onSuccess { account ->
                val repo = BackendRepository(context.applicationContext)
                val authResult = repo.authWithGoogle(
                    idToken = account.idToken,
                    googleEmail = account.email
                )

                authResult.onSuccess {
                    _uiState.value = _uiState.value.copy(
                        isGoogleSigningIn = false,
                        googleSignInMessage = AppLocaleManager.tr(
                            "Успешный вход через Google (${account.email})",
                            "Successfully signed in with Google (${account.email})"
                        )
                    )
                    onSuccess(account)
                }.onFailure { err ->
                    if (err is ApiException && (err.errorCode == "DEVICE_LIMIT_REACHED" || err.httpCode == 403 && err.message?.contains("limit", ignoreCase = true) == true)) {
                        _uiState.value = _uiState.value.copy(
                            isGoogleSigningIn = false,
                            showDeviceLimitDialog = true,
                            pendingGoogleAccount = account,
                            googleSignInMessage = AppLocaleManager.tr(
                                "Превышен лимит устройств (максимум 2 активных устройства на Google-аккаунт).",
                                "Device limit reached (max 2 active devices per Google account)."
                            )
                        )
                    } else {
                        val errorMsg = com.aetnox.cooking.data.remote.NetworkDiagnostics.formatErrorMessage(context, err)
                        _uiState.value = _uiState.value.copy(
                            isGoogleSigningIn = false,
                            googleSignInMessage = errorMsg
                        )
                        onError(errorMsg)
                    }
                }
            }.onFailure { err ->
                if (err is androidx.credentials.exceptions.GetCredentialCancellationException) {
                    _uiState.value = _uiState.value.copy(isGoogleSigningIn = false)
                } else {
                    val errorMsg = err.localizedMessage ?: AppLocaleManager.tr("Ошибка Google Sign-In", "Google Sign-In failed")
                    _uiState.value = _uiState.value.copy(
                        isGoogleSigningIn = false,
                        googleSignInMessage = errorMsg
                    )
                    onError(errorMsg)
                }
            }
        }
    }

    fun confirmEvictOldestAndSignIn(
        context: Context,
        onSuccess: (com.aetnox.cooking.data.remote.GoogleSignInAccount) -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val account = _uiState.value.pendingGoogleAccount ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isGoogleSigningIn = true,
                showDeviceLimitDialog = false,
                googleSignInMessage = null
            )
            val repo = BackendRepository(context.applicationContext)
            val authResult = repo.authWithGoogle(
                idToken = account.idToken,
                googleEmail = account.email,
                evictOldest = true
            )
            authResult.onSuccess {
                _uiState.value = _uiState.value.copy(
                    isGoogleSigningIn = false,
                    pendingGoogleAccount = null,
                    googleSignInMessage = AppLocaleManager.tr(
                        "Успешный вход через Google (${account.email})",
                        "Successfully signed in with Google (${account.email})"
                    )
                )
                onSuccess(account)
            }.onFailure { err ->
                val errorMsg = com.aetnox.cooking.data.remote.NetworkDiagnostics.formatErrorMessage(context, err)
                _uiState.value = _uiState.value.copy(
                    isGoogleSigningIn = false,
                    googleSignInMessage = errorMsg
                )
                onError(errorMsg)
            }
        }
    }

    fun dismissDeviceLimitDialog() {
        _uiState.value = _uiState.value.copy(
            showDeviceLimitDialog = false,
            pendingGoogleAccount = null
        )
    }

    fun logoutSession(context: Context, onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoggingOut = true)
            val repo = BackendRepository(context.applicationContext)
            repo.logout()
            _uiState.value = _uiState.value.copy(isLoggingOut = false)
            onLoggedOut()
        }
    }

    fun updateAnalyticsLevel(
        context: Context,
        level: com.aetnox.cooking.domain.analytics.AnalyticsLevel,
        markExplicitChoice: Boolean = true,
        onDone: () -> Unit = {}
    ) {
        if (_uiState.value.isUpdatingAnalytics) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isUpdatingAnalytics = true,
                analyticsStatusMessage = null
            )
            val repo = BackendRepository(context.applicationContext)
            val res = repo.updateAnalyticsPreferences(level, markExplicitChoice)
            val hasSession = SessionManager.getToken(context.applicationContext) != null
            val msg = when {
                res.isSuccess -> AppLocaleManager.tr(
                    "Режим приватности сохранён.",
                    "Privacy preference saved."
                )
                !hasSession -> AppLocaleManager.tr(
                    "Режим приватности сохранён локально.",
                    "Privacy preference saved locally."
                )
                else -> AppLocaleManager.tr(
                    "Сохранено локально (синхронизируется при подключении к серверу).",
                    "Saved locally (will sync when server is reachable)."
                )
            }
            _uiState.value = _uiState.value.copy(
                isUpdatingAnalytics = false,
                analyticsStatusMessage = msg
            )
            onDone()
        }
    }

    fun uploadRecipeToCloud(context: Context, recipeId: Long, isPublic: Boolean, onResult: (Result<String>) -> Unit) {
        viewModelScope.launch {
            try {
                val jsonStr = repository.exportSingleRecipeJson(recipeId)
                val recipeWithDetails = repository.getRecipeByIdSync(recipeId)
                    ?: throw IllegalStateException(AppLocaleManager.tr("Рецепт не найден", "Recipe not found"))

                val cloudId = recipeWithDetails.recipe.cloudId?.takeIf { it.isNotBlank() } ?: recipeWithDetails.recipe.recipeId
                AppLogger.i("CloudUpload", "BackupVM upload start: '${recipeWithDetails.recipe.title}' (localId=$recipeId, cloudId=$cloudId, isPublic=$isPublic)")
                val repo = BackendRepository(context.applicationContext)

                val result = repo.uploadRecipe(
                    recipeId = cloudId,
                    payloadJson = jsonStr,
                    isPublic = isPublic
                )

                result.onSuccess { resp ->
                    AppLogger.i("CloudUpload", "BackupVM upload ok: '${recipeWithDetails.recipe.title}' -> ${resp.recipeId}")
                    repository.updateRecipeCloudInfo(recipeId, cloudId, resp.accessCode)
                    viewModelScope.launch {
                        repo.getUserStatus(forceRefresh = true)
                    }
                    onResult(Result.success(cloudId))
                }.onFailure { err ->
                    AppLogger.e("CloudUpload", "BackupVM upload failed: '${recipeWithDetails.recipe.title}' (localId=$recipeId, cloudId=$cloudId)", err)
                    onResult(Result.failure(err))
                }
            } catch (e: Exception) {
                AppLogger.e("CloudUpload", "BackupVM upload exception (localId=$recipeId)", e)
                onResult(Result.failure(e))
            }
        }
    }

    fun exportFullBackup(onJsonReady: (String) -> Unit) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isExporting = true, message = null, error = null)
            try {
                val jsonStr = repository.exportFullBackupJson()
                _uiState.value = _uiState.value.copy(
                    isExporting = false,
                    message = AppLocaleManager.tr("Бэкап успешно создан!", "Backup successfully created!")
                )
                com.aetnox.cooking.domain.analytics.AnalyticsManager.trackBackupAction("json_export", success = true)
                onJsonReady(jsonStr)
            } catch (e: Exception) {
                com.aetnox.cooking.domain.analytics.AnalyticsManager.trackBackupAction("json_export", success = false)
                com.aetnox.cooking.domain.analytics.AnalyticsManager.trackNonFatalError("settings_backup", e, "exportFullBackup")
                _uiState.value = _uiState.value.copy(
                    isExporting = false,
                    error = "${AppLocaleManager.tr("Ошибка при создании бэкапа:", "Error creating backup:")} ${e.localizedMessage}"
                )
            }
        }
    }

    fun importFullBackup(jsonStr: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isImporting = true, message = null, error = null)
            try {
                repository.importFullBackupJson(jsonStr)
                _uiState.value = _uiState.value.copy(
                    isImporting = false,
                    message = AppLocaleManager.tr("База данных успешно восстановлена!", "Database successfully restored!")
                )
                com.aetnox.cooking.domain.analytics.AnalyticsManager.trackBackupAction("json_import", success = true)
                onSuccess()
            } catch (e: Exception) {
                com.aetnox.cooking.domain.analytics.AnalyticsManager.trackBackupAction("json_import", success = false)
                com.aetnox.cooking.domain.analytics.AnalyticsManager.trackNonFatalError("settings_backup", e, "importFullBackup")
                _uiState.value = _uiState.value.copy(
                    isImporting = false,
                    error = "${AppLocaleManager.tr("Ошибка при импорте базы данных:", "Error importing database:")} ${e.localizedMessage}"
                )
            }
        }
    }

    fun importSingleRecipe(jsonStr: String, onSuccess: (Long) -> Unit) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isImporting = true, message = null, error = null)
            try {
                val importedIds = repository.importRecipesJsonMerge(jsonStr)
                val count = importedIds.size
                _uiState.value = _uiState.value.copy(
                    isImporting = false,
                    message = if (count > 1) {
                        AppLocaleManager.tr("Импортировано рецептов: $count!", "Imported $count recipes!")
                    } else {
                        AppLocaleManager.tr("Рецепт успешно импортирован!", "Recipe successfully imported!")
                    }
                )
                onSuccess(importedIds.firstOrNull() ?: 0L)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isImporting = false,
                    error = "${AppLocaleManager.tr("Ошибка при импорте рецепта:", "Error importing recipe:")} ${e.localizedMessage}"
                )
            }
        }
    }

    fun addSampleDemoRecipe() {
        viewModelScope.launch {
            try {
                repository.addSampleDemoRecipe()
                _uiState.value = _uiState.value.copy(
                    message = AppLocaleManager.tr("Рецепт-образец «Шведские булочки с корицей» добавлен!", "Sample recipe 'Swedish Cinnamon Buns' added!")
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "${AppLocaleManager.tr("Не удалось добавить образец:", "Failed to add sample:")} ${e.localizedMessage}"
                )
            }
        }
    }

    fun loadDriveBackups(context: Context) {
        viewModelScope.launch {
            val isAuth = com.aetnox.cooking.data.remote.drive.GoogleDriveManager.isDriveAuthorized(context)
            _uiState.value = _uiState.value.copy(
                isDriveAuthorized = isAuth,
                isLoadingDriveBackups = isAuth
            )
            if (!isAuth) return@launch

            val res = com.aetnox.cooking.data.local.DriveBackupService.getDriveBackups(context)
            res.onSuccess { list ->
                _uiState.value = _uiState.value.copy(
                    isLoadingDriveBackups = false,
                    driveBackups = list
                )
            }.onFailure { err ->
                if (err is com.aetnox.cooking.data.remote.drive.DriveAuthExpiredException) {
                    _uiState.value = _uiState.value.copy(
                        isLoadingDriveBackups = false,
                        isDriveAuthorized = false,
                        driveBackups = emptyList(),
                        error = com.aetnox.cooking.ui.util.AppLocaleManager.tr(
                            "Сессия Google Диска истекла. Подключите его заново.",
                            "Google Drive session expired. Please reconnect."
                        )
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoadingDriveBackups = false,
                        error = err.localizedMessage
                    )
                }
            }
        }
    }

    fun deleteDriveBackup(context: Context, fileId: String) {
        viewModelScope.launch {
            val res = com.aetnox.cooking.data.remote.drive.GoogleDriveManager.deleteFile(context, fileId)
            if (res.isSuccess) {
                loadDriveBackups(context)
            }
        }
    }

    fun requestDriveAuthorization(
        activity: android.app.Activity,
        onResolutionRequired: (android.app.PendingIntent) -> Unit,
        onError: (String) -> Unit
    ) {
        com.aetnox.cooking.data.remote.drive.GoogleDriveManager.requestDriveAccess(
            activity = activity,
            onSuccess = {
                _uiState.value = _uiState.value.copy(isDriveAuthorized = true)
                loadDriveBackups(activity)
            },
            onResolutionRequired = onResolutionRequired,
            onError = { e ->
                val msg = e.localizedMessage ?: "Drive auth error"
                _uiState.value = _uiState.value.copy(error = msg)
                onError(msg)
            }
        )
    }

    fun createAndUploadDriveBackup(
        context: Context,
        backupName: String,
        preset: com.aetnox.cooking.data.local.MediaBackupPreset,
        options: com.aetnox.cooking.data.local.BackupCreateOptions = com.aetnox.cooking.data.local.BackupCreateOptions(),
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isUploadingDriveBackup = true,
                driveBackupProgressText = AppLocaleManager.tr("Подготовка архива...", "Preparing archive..."),
                driveBackupProgressFraction = 0f,
                quotaAlert = null
            )
            try {
                val allRecipes = if (options.includeRecipes) repository.recipeDao.getAllRecipesWithDetailsSync() else emptyList()
                val extra = prepareBackupExtraData(context, options)
                val tempZip = java.io.File(context.cacheDir, "temp_upload_${System.currentTimeMillis()}.zip")
                tempZip.parentFile?.mkdirs()

                java.io.FileOutputStream(tempZip).use { fos ->
                    com.aetnox.cooking.data.local.BackupArchiveManager.createBackupZip(
                        context = context,
                        backupName = backupName,
                        preset = preset,
                        recipes = allRecipes,
                        outputStream = fos,
                        collections = extra.collections,
                        authors = extra.authors,
                        settings = extra.settings,
                        cart = extra.cart,
                        onProgress = { fraction, text ->
                            _uiState.value = _uiState.value.copy(
                                driveBackupProgressFraction = fraction,
                                driveBackupProgressText = text
                            )
                        }
                    )
                }

                val uploadRes = com.aetnox.cooking.data.local.DriveBackupService.uploadBackupToDrive(
                    context = context,
                    backupFile = tempZip,
                    backupName = backupName,
                    preset = preset,
                    autoRotate = true,
                    onProgress = { fraction, text ->
                        _uiState.value = _uiState.value.copy(
                            driveBackupProgressFraction = fraction,
                            driveBackupProgressText = text
                        )
                    }
                )

                tempZip.delete()

                uploadRes.onSuccess {
                    _uiState.value = _uiState.value.copy(
                        isUploadingDriveBackup = false,
                        driveBackupProgressText = null,
                        message = AppLocaleManager.tr("✅ Бэкап «$backupName» успешно выгружен на Google Диск!", "✅ Backup '$backupName' successfully uploaded to Google Drive!")
                    )
                    com.aetnox.cooking.domain.analytics.AnalyticsManager.trackBackupAction("drive_upload", success = true, mediaPreset = preset.name)
                    loadDriveBackups(context)
                    onSuccess()
                }.onFailure { err ->
                    com.aetnox.cooking.domain.analytics.AnalyticsManager.trackBackupAction("drive_upload", success = false, mediaPreset = preset.name)
                    com.aetnox.cooking.domain.analytics.AnalyticsManager.trackNonFatalError("settings_backup", err, "driveUpload")
                    _uiState.value = _uiState.value.copy(isUploadingDriveBackup = false, driveBackupProgressText = null)
                    if (err is com.aetnox.cooking.data.local.QuotaException) {
                        _uiState.value = _uiState.value.copy(quotaAlert = err.alert)
                    } else {
                        _uiState.value = _uiState.value.copy(error = err.localizedMessage)
                    }
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isUploadingDriveBackup = false,
                    driveBackupProgressText = null,
                    error = e.localizedMessage
                )
            }
        }
    }

    fun exportLocalZip(
        context: Context,
        uri: android.net.Uri,
        backupName: String,
        preset: com.aetnox.cooking.data.local.MediaBackupPreset,
        options: com.aetnox.cooking.data.local.BackupCreateOptions = com.aetnox.cooking.data.local.BackupCreateOptions(),
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isExporting = true,
                message = AppLocaleManager.tr("Создание локального архива...", "Creating local archive...")
            )
            try {
                val allRecipes = if (options.includeRecipes) repository.recipeDao.getAllRecipesWithDetailsSync() else emptyList()
                val extra = prepareBackupExtraData(context, options)
                context.contentResolver.openOutputStream(uri)?.use { os ->
                    com.aetnox.cooking.data.local.BackupArchiveManager.createBackupZip(
                        context = context,
                        backupName = backupName,
                        preset = preset,
                        recipes = allRecipes,
                        outputStream = os,
                        collections = extra.collections,
                        authors = extra.authors,
                        settings = extra.settings,
                        cart = extra.cart
                    )
                }
                _uiState.value = _uiState.value.copy(
                    isExporting = false,
                    message = AppLocaleManager.tr("✅ Архив «$backupName» успешно сохранён на устройство!", "✅ Archive '$backupName' successfully saved to device!")
                )
                onSuccess()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isExporting = false,
                    error = e.localizedMessage
                )
            }
        }
    }

    fun previewDriveBackup(context: Context, driveFile: com.aetnox.cooking.data.remote.drive.DriveFileItem) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isPreviewingBackup = true,
                selectiveRestoreProgressText = AppLocaleManager.tr("Скачивание бэкапа для анализа...", "Downloading backup for analysis...")
            )
            try {
                val previewDir = java.io.File(context.cacheDir, "backup_preview").apply { mkdirs() }
                val tempFile = java.io.File(previewDir, "${driveFile.id}.zip")

                val downloadRes = com.aetnox.cooking.data.remote.drive.GoogleDriveManager.downloadFile(context, driveFile.id)
                if (downloadRes.isFailure) {
                    _uiState.value = _uiState.value.copy(
                        isPreviewingBackup = false,
                        selectiveRestoreProgressText = null,
                        error = downloadRes.exceptionOrNull()?.localizedMessage
                    )
                    return@launch
                }

                tempFile.writeBytes(downloadRes.getOrNull()!!)

                val localRecipes = repository.recipeDao.getAllRecipesWithDetailsSync()
                val diffResult = com.aetnox.cooking.data.local.BackupArchiveManager.inspectBackupArchive(
                    zipFile = tempFile,
                    localRecipes = localRecipes
                )

                val defaultSelectedRecipes = (diffResult.newRecipes + diffResult.changedRecipes)
                    .map { it.manifestItem.recipeId }
                    .toSet()

                _uiState.value = _uiState.value.copy(
                    isPreviewingBackup = false,
                    selectiveRestoreProgressText = null,
                    backupDiffResult = diffResult,
                    previewTempFile = tempFile,
                    selectedRestoreRecipeIds = defaultSelectedRecipes,
                    selectedRestoreCollectionIds = diffResult.collections.map { it.collectionId }.toSet(),
                    selectedRestoreAuthorSlugs = diffResult.authors.map { it.authorSlug }.toSet(),
                    restoreSettingsChecked = diffResult.settings != null,
                    restoreCartChecked = diffResult.cart != null && (diffResult.cart.customItems.isNotEmpty() || diffResult.cart.checkedKeys.isNotEmpty())
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isPreviewingBackup = false,
                    selectiveRestoreProgressText = null,
                    error = AppLocaleManager.tr("Не удалось открыть бэкап: ${e.localizedMessage}", "Failed to open backup: ${e.localizedMessage}")
                )
            }
        }
    }

    fun previewLocalZip(context: Context, uri: android.net.Uri) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isPreviewingBackup = true,
                selectiveRestoreProgressText = AppLocaleManager.tr("Чтение файла бэкапа...", "Reading backup file...")
            )
            try {
                val previewDir = java.io.File(context.cacheDir, "backup_preview").apply { mkdirs() }
                val tempFile = java.io.File(previewDir, "local_preview_${System.currentTimeMillis()}.zip")

                context.contentResolver.openInputStream(uri)?.use { input ->
                    java.io.FileOutputStream(tempFile).use { out ->
                        input.copyTo(out)
                    }
                }

                val localRecipes = repository.recipeDao.getAllRecipesWithDetailsSync()
                val diffResult = com.aetnox.cooking.data.local.BackupArchiveManager.inspectBackupArchive(
                    zipFile = tempFile,
                    localRecipes = localRecipes
                )

                val defaultSelectedRecipes = (diffResult.newRecipes + diffResult.changedRecipes)
                    .map { it.manifestItem.recipeId }
                    .toSet()

                _uiState.value = _uiState.value.copy(
                    isPreviewingBackup = false,
                    selectiveRestoreProgressText = null,
                    backupDiffResult = diffResult,
                    previewTempFile = tempFile,
                    selectedRestoreRecipeIds = defaultSelectedRecipes,
                    selectedRestoreCollectionIds = diffResult.collections.map { it.collectionId }.toSet(),
                    selectedRestoreAuthorSlugs = diffResult.authors.map { it.authorSlug }.toSet(),
                    restoreSettingsChecked = diffResult.settings != null,
                    restoreCartChecked = diffResult.cart != null && (diffResult.cart.customItems.isNotEmpty() || diffResult.cart.checkedKeys.isNotEmpty())
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isPreviewingBackup = false,
                    selectiveRestoreProgressText = null,
                    error = AppLocaleManager.tr("Ошибка чтения архива: ${e.localizedMessage}", "Failed to read archive: ${e.localizedMessage}")
                )
            }
        }
    }

    fun toggleSelectRecipeForRestore(recipeId: String) {
        val current = _uiState.value.selectedRestoreRecipeIds.toMutableSet()
        if (current.contains(recipeId)) current.remove(recipeId) else current.add(recipeId)
        _uiState.value = _uiState.value.copy(selectedRestoreRecipeIds = current)
    }

    fun toggleSelectCollectionForRestore(collectionId: String) {
        val current = _uiState.value.selectedRestoreCollectionIds.toMutableSet()
        if (current.contains(collectionId)) current.remove(collectionId) else current.add(collectionId)
        _uiState.value = _uiState.value.copy(selectedRestoreCollectionIds = current)
    }

    fun toggleSelectAuthorForRestore(authorSlug: String) {
        val current = _uiState.value.selectedRestoreAuthorSlugs.toMutableSet()
        if (current.contains(authorSlug)) current.remove(authorSlug) else current.add(authorSlug)
        _uiState.value = _uiState.value.copy(selectedRestoreAuthorSlugs = current)
    }

    fun toggleRestoreSettings() {
        _uiState.value = _uiState.value.copy(restoreSettingsChecked = !_uiState.value.restoreSettingsChecked)
    }

    fun toggleRestoreCart() {
        _uiState.value = _uiState.value.copy(restoreCartChecked = !_uiState.value.restoreCartChecked)
    }

    fun toggleAllRecipesForRestore() {
        val allIds = _uiState.value.backupDiffResult?.manifest?.recipes?.map { it.recipeId }?.toSet() ?: emptySet()
        val next = if (_uiState.value.selectedRestoreRecipeIds.size == allIds.size) emptySet() else allIds
        _uiState.value = _uiState.value.copy(selectedRestoreRecipeIds = next)
    }

    fun toggleAllCollectionsForRestore() {
        val allIds = _uiState.value.backupDiffResult?.collections?.map { it.collectionId }?.toSet() ?: emptySet()
        val next = if (_uiState.value.selectedRestoreCollectionIds.size == allIds.size) emptySet() else allIds
        _uiState.value = _uiState.value.copy(selectedRestoreCollectionIds = next)
    }

    fun toggleAllAuthorsForRestore() {
        val allSlugs = _uiState.value.backupDiffResult?.authors?.map { it.authorSlug }?.toSet() ?: emptySet()
        val next = if (_uiState.value.selectedRestoreAuthorSlugs.size == allSlugs.size) emptySet() else allSlugs
        _uiState.value = _uiState.value.copy(selectedRestoreAuthorSlugs = next)
    }

    fun selectAllForRestore() {
        val diff = _uiState.value.backupDiffResult ?: return
        _uiState.value = _uiState.value.copy(
            selectedRestoreRecipeIds = diff.manifest.recipes.map { it.recipeId }.toSet(),
            selectedRestoreCollectionIds = diff.collections.map { it.collectionId }.toSet(),
            selectedRestoreAuthorSlugs = diff.authors.map { it.authorSlug }.toSet(),
            restoreSettingsChecked = diff.settings != null,
            restoreCartChecked = diff.cart != null && (diff.cart.customItems.isNotEmpty() || diff.cart.checkedKeys.isNotEmpty())
        )
    }

    fun deselectAllForRestore() {
        _uiState.value = _uiState.value.copy(
            selectedRestoreRecipeIds = emptySet(),
            selectedRestoreCollectionIds = emptySet(),
            selectedRestoreAuthorSlugs = emptySet(),
            restoreSettingsChecked = false,
            restoreCartChecked = false
        )
    }

    private data class BackupExtraData(
        val collections: List<com.aetnox.cooking.data.local.BackupCollectionDto>,
        val authors: List<com.aetnox.cooking.data.local.BackupAuthorDto>,
        val settings: com.aetnox.cooking.data.local.BackupSettingsDto?,
        val cart: com.aetnox.cooking.data.local.BackupCartDto?
    )

    private suspend fun prepareBackupExtraData(
        context: Context,
        options: com.aetnox.cooking.data.local.BackupCreateOptions
    ): BackupExtraData {
        val colDao = repository.localCollectionDao
        val cols = if (options.includeCollections) {
            colDao?.getAllCollectionsSync().orEmpty().map { col ->
                val rIds = colDao?.getRecipeIdsForCollection(col.collectionId).orEmpty()
                com.aetnox.cooking.data.local.BackupCollectionDto(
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
        } else emptyList()

        val authorDao = repository.favoriteAuthorDao
        val authors = if (options.includeAuthors) {
            authorDao?.getAllFavoriteAuthorsSync().orEmpty().map { a ->
                com.aetnox.cooking.data.local.BackupAuthorDto(
                    authorSlug = a.authorSlug,
                    displayName = a.displayName,
                    addedAt = a.addedAt,
                    lastCheckedAt = a.lastCheckedAt
                )
            }
        } else emptyList()

        val settingsDto = if (options.includeSettings) {
            val appSettings = com.aetnox.cooking.data.local.AppSettingsManager.getSettings(context)
            com.aetnox.cooking.data.local.BackupSettingsDto(
                themeStyle = appSettings.themeStyle.name,
                syncMode = appSettings.syncMode.name,
                maxBackupStorageMb = appSettings.maxBackupStorageMb,
                maxBackupCount = appSettings.maxBackupCount,
                defaultMediaPreset = appSettings.defaultMediaPreset.name,
                handsFreeVoiceEnabled = appSettings.handsFreeVoiceEnabled,
                appTheme = com.aetnox.cooking.ui.theme.ThemeManager.currentTheme.value.name,
                appFont = appSettings.appFont.name,
                useCustomRecipeFont = appSettings.useCustomRecipeFont,
                defaultCookbookSection = appSettings.defaultCookbookSection.name,
                readingLanguage = appSettings.readingLanguage,
                aiSearchMode = appSettings.aiSearchMode,
                appLanguage = AppLocaleManager.currentLanguage.value.code,
                viewMode = com.aetnox.cooking.ui.util.ViewModeManager.currentViewMode.value.name
            )
        } else null

        val cartDto = if (options.includeCart) {
            val (customItems, checkedKeys) = com.aetnox.cooking.ui.util.CartManager.getBackupSnapshot(context)
            if (customItems.isNotEmpty() || checkedKeys.isNotEmpty()) {
                com.aetnox.cooking.data.local.BackupCartDto(
                    customItems = customItems,
                    checkedKeys = checkedKeys.toList()
                )
            } else null
        } else null

        return BackupExtraData(cols, authors, settingsDto, cartDto)
    }

    fun executeSelectiveRestore(context: Context, restoreAll: Boolean = false, onSuccess: () -> Unit = {}) {
        val tempFile = _uiState.value.previewTempFile ?: return
        val state = _uiState.value
        val selectedIds = if (restoreAll) null else state.selectedRestoreRecipeIds
        val selectedCollections = if (restoreAll) null else state.selectedRestoreCollectionIds
        val selectedAuthors = if (restoreAll) null else state.selectedRestoreAuthorSlugs
        val doSettings = if (restoreAll) (state.backupDiffResult?.settings != null) else state.restoreSettingsChecked
        val doCart = if (restoreAll) (state.backupDiffResult?.cart != null) else state.restoreCartChecked

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isRestoringSelective = true,
                selectiveRestoreProgressText = AppLocaleManager.tr("Восстановление данных...", "Restoring data...")
            )
            try {
                com.aetnox.cooking.data.local.BackupArchiveManager.restoreSelectedRecipes(
                    context = context,
                    zipFile = tempFile,
                    selectedRecipeIds = selectedIds,
                    recipeDao = repository.recipeDao,
                    localCollectionDao = repository.localCollectionDao,
                    favoriteAuthorDao = repository.favoriteAuthorDao,
                    selectedCollectionIds = selectedCollections,
                    selectedAuthorSlugs = selectedAuthors,
                    restoreSettings = doSettings,
                    restoreCart = doCart,
                    onProgress = { _, text ->
                        _uiState.value = _uiState.value.copy(selectiveRestoreProgressText = text)
                    }
                )
                tempFile.delete()
                _uiState.value = _uiState.value.copy(
                    isRestoringSelective = false,
                    selectiveRestoreProgressText = null,
                    backupDiffResult = null,
                    previewTempFile = null,
                    selectedRestoreRecipeIds = emptySet(),
                    selectedRestoreCollectionIds = emptySet(),
                    selectedRestoreAuthorSlugs = emptySet(),
                    restoreSettingsChecked = false,
                    restoreCartChecked = false,
                    message = AppLocaleManager.tr("🎉 Восстановление успешно завершено!", "🎉 Restore successfully completed!")
                )
                onSuccess()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isRestoringSelective = false,
                    selectiveRestoreProgressText = null,
                    error = AppLocaleManager.tr("Ошибка восстановления: ${e.localizedMessage}", "Restore failed: ${e.localizedMessage}")
                )
            }
        }
    }

    fun dismissBackupPreview() {
        _uiState.value.previewTempFile?.delete()
        _uiState.value = _uiState.value.copy(
            backupDiffResult = null,
            previewTempFile = null,
            selectedRestoreRecipeIds = emptySet(),
            selectedRestoreCollectionIds = emptySet(),
            selectedRestoreAuthorSlugs = emptySet(),
            restoreSettingsChecked = false,
            restoreCartChecked = false
        )
    }

    fun dismissQuotaAlert() {
        _uiState.value = _uiState.value.copy(quotaAlert = null)
    }

    fun updateMaxStorageLimit(context: Context, newLimitMb: Int) {
        viewModelScope.launch {
            com.aetnox.cooking.data.local.AppSettingsManager.setMaxBackupStorageMb(context, newLimitMb)
            _uiState.value = _uiState.value.copy(quotaAlert = null)
        }
    }

    fun performDriveSync(context: Context) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isSyncing = true,
                syncResultMessage = null
            )
            val res = com.aetnox.cooking.data.local.DriveSyncManager.performSync(context, repository)
            res.onSuccess { r ->
                _uiState.value = _uiState.value.copy(
                    isSyncing = false,
                    syncResultMessage = r.message
                )
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isSyncing = false,
                    syncResultMessage = AppLocaleManager.tr("❌ Ошибка синхронизации: ${err.localizedMessage}", "❌ Sync error: ${err.localizedMessage}")
                )
            }
        }
    }

    fun setSyncEnabled(context: Context, enabled: Boolean) {
        viewModelScope.launch {
            com.aetnox.cooking.data.local.AppSettingsManager.setSyncEnabled(context, enabled)
            if (enabled && !com.aetnox.cooking.data.remote.drive.GoogleDriveManager.isDriveAuthorized(context)) {
                _uiState.value = _uiState.value.copy(
                    message = AppLocaleManager.tr("Для работы синхронизации авторизуйте доступ к Google Диску", "To use sync, authorize access to Google Drive")
                )
            }
        }
    }

    fun setSyncMode(context: Context, mode: com.aetnox.cooking.data.local.SyncMode) {
        viewModelScope.launch {
            com.aetnox.cooking.data.local.AppSettingsManager.setSyncMode(context, mode)
        }
    }

    fun testGeminiConnection(context: Context) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isTestingGemini = true, geminiTestMessage = null)
            val result = GeminiApiService.testConnection(context)
            result.onSuccess { msg ->
                _uiState.value = _uiState.value.copy(
                    isTestingGemini = false,
                    geminiTestMessage = msg
                )
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isTestingGemini = false,
                    geminiTestMessage = "❌ ${AppLocaleManager.tr("Ошибка подключения:", "Connection error:")} ${err.localizedMessage}"
                )
            }
        }
    }

    fun fetchModels(context: Context) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isFetchingModels = true, fetchedModelsMessage = null)
            val result = GeminiApiService.fetchAvailableModels(context)
            result.onSuccess { models ->
                _uiState.value = _uiState.value.copy(
                    isFetchingModels = false,
                    fetchedModels = models,
                    fetchedModelsMessage = "✅ ${AppLocaleManager.tr("Успешно загружено моделей с сервера:", "Successfully loaded models from server:")} ${models.size}"
                )
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isFetchingModels = false,
                    fetchedModelsMessage = "❌ ${AppLocaleManager.tr("Не удалось загрузить модели:", "Failed to load models:")} ${err.localizedMessage}"
                )
            }
        }
    }

    fun testDnsResolution(context: Context) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isTestingDns = true, dnsTestMessage = null)
            val result = DnsTester.testResolution(context)
            result.onSuccess { msg ->
                _uiState.value = _uiState.value.copy(
                    isTestingDns = false,
                    dnsTestMessage = msg
                )
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isTestingDns = false,
                    dnsTestMessage = "❌ ${AppLocaleManager.tr("Ошибка DNS:", "DNS error:")} ${err.localizedMessage}"
                )
            }
        }
    }

    fun runBatchLegacyTimerMigration(context: Context) {
        if (_uiState.value.isMigratingLegacyTimers) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isMigratingLegacyTimers = true,
                error = null
            )
            try {
                val report = repository.migrateAllLegacyTimersWithReport(context.applicationContext)
                _uiState.value = _uiState.value.copy(
                    isMigratingLegacyTimers = false,
                    legacyTimerMigrationReport = report
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isMigratingLegacyTimers = false,
                    error = "${AppLocaleManager.tr("Ошибка миграции таймеров:", "Timer migration error:")} ${e.localizedMessage}"
                )
            }
        }
    }

    fun dismissLegacyTimerMigrationReport() {
        _uiState.value = _uiState.value.copy(legacyTimerMigrationReport = null)
    }

    fun migrateLegacyIngredientReferences() {
        if (_uiState.value.isMigratingIngredientRefs) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isMigratingIngredientRefs = true, error = null)
            try {
                val updatedCount = repository.migrateLegacyIngredientReferences()
                _uiState.value = _uiState.value.copy(
                    isMigratingIngredientRefs = false,
                    message = if (updatedCount > 0) {
                        AppLocaleManager.tr("Обновлены ссылки ингредиентов в рецептах: $updatedCount", "Updated ingredient references in $updatedCount recipes")
                    } else {
                        AppLocaleManager.tr("Все ссылки ингредиентов уже актуальны", "All ingredient references are already up to date")
                    }
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isMigratingIngredientRefs = false,
                    error = "${AppLocaleManager.tr("Ошибка миграции ссылок:", "Reference migration error:")} ${e.localizedMessage}"
                )
            }
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(message = null, error = null, geminiTestMessage = null)
    }

    class Factory(private val repository: RecipeRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BackupViewModel(repository) as T
        }
    }
}
