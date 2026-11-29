package com.aetnox.cooking.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import com.aetnox.cooking.ui.theme.Checkbox
import com.aetnox.cooking.ui.theme.TextButton
import com.aetnox.cooking.ui.theme.OutlinedButton
import com.aetnox.cooking.ui.theme.AlertDialog
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aetnox.cooking.ui.theme.Dialog
import com.aetnox.cooking.ui.theme.LocalCookinWindowLayout
import com.aetnox.cooking.data.entity.LocalCollectionEntity
import com.aetnox.cooking.data.repository.RecipeRepository
import com.aetnox.cooking.ui.util.AppLocaleManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Box
import com.aetnox.cooking.ui.theme.cookinAnimateItem
import com.aetnox.cooking.ui.theme.cookinStaggeredEntrance
import androidx.compose.foundation.lazy.itemsIndexed

@Composable
fun AddToCollectionDialog(
    recipeId: Long,
    recipeTitle: String,
    repository: RecipeRepository,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var collections by remember { mutableStateOf<List<LocalCollectionEntity>>(emptyList()) }
    var selectedCollectionIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var isLoading by remember { mutableStateOf(true) }
    var showCreateDialog by remember { mutableStateOf(false) }

    var targetRecipeGlobalId by remember { mutableStateOf("") }

    LaunchedEffect(recipeId) {
        val recipeItem = repository.getRecipeById(recipeId).first()
        val globalId = recipeItem?.recipe?.recipeId?.ifBlank { null } ?: "rcp_$recipeId"
        targetRecipeGlobalId = globalId

        val allCols = repository.getAllLocalCollections().first()
        val allRefs = repository.getAllLocalCollectionCrossRefs().first()

        val containingColIds = allRefs.filter { it.recipeId == globalId || it.recipeId == recipeId.toString() }
            .map { it.collectionId }
            .toSet()

        collections = allCols
        selectedCollectionIds = containingColIds
        isLoading = false
    }

    val windowLayout = LocalCookinWindowLayout.current
    val listState = rememberLazyListState()

    Dialog(onDismissRequest = onDismiss) {
        AdaptiveCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = AppLocaleManager.tr("Добавить в подборку", "Add to Collection"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = recipeTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (isLoading) {
                    Box(modifier = Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
                        com.aetnox.cooking.ui.theme.CookinLoadingIndicator(modifier = Modifier.size(24.dp))
                    }
                } else {
                    OutlinedButton(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(AppLocaleManager.tr("Новая подборка", "New Collection"))
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (collections.isEmpty()) {
                        Text(
                            text = AppLocaleManager.tr("У вас пока нет подборок", "No collections yet"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.heightIn(max = (windowLayout.heightDp * 0.45f).coerceAtMost(240.dp)),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            itemsIndexed(collections, key = { _, it -> it.collectionId }) { cookinIdx, col ->
Box(modifier = cookinAnimateItem(withPlacement = true, withFadeIn = false).cookinStaggeredEntrance(cookinIdx)) {
                                val isChecked = selectedCollectionIds.contains(col.collectionId)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val newSet = if (isChecked) {
                                                selectedCollectionIds - col.collectionId
                                            } else {
                                                selectedCollectionIds + col.collectionId
                                            }
                                            selectedCollectionIds = newSet
                                            scope.launch {
                                                val idToUse = targetRecipeGlobalId.ifBlank { recipeId.toString() }
                                                repository.toggleRecipeInCollection(col.collectionId, idToUse, !isChecked)
                                            }
                                        }
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = null
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = col.title,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }}
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) {
                        Text(AppLocaleManager.tr("Готово", "Done"))
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var newTitle by remember { mutableStateOf("") }
        var newDesc by remember { mutableStateOf("") }
        var newCoverUri by remember { mutableStateOf<String?>(null) }

        val photoPickerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
            contract = androidx.activity.result.contract.ActivityResultContracts.GetContent()
        ) { uri: android.net.Uri? ->
            if (uri != null) {
                newCoverUri = uri.toString()
            }
        }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(AppLocaleManager.tr("Новая подборка", "New Collection")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        label = { Text(AppLocaleManager.tr("Название", "Title")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newDesc,
                        onValueChange = { newDesc = it },
                        label = { Text(AppLocaleManager.tr("Описание (опционально)", "Description (optional)")) },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (newCoverUri == null)
                                AppLocaleManager.tr("Обложка не выбрана", "No cover selected")
                            else
                                AppLocaleManager.tr("Обложка выбрана ✓", "Cover selected ✓"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = { photoPickerLauncher.launch("image/*") },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(AppLocaleManager.tr("Фото", "Photo"), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newTitle.isNotBlank()) {
                            scope.launch {
                                val newId = LocalCollectionEntity.generateCollectionId()
                                val entity = LocalCollectionEntity(
                                    collectionId = newId,
                                    title = newTitle.trim(),
                                    description = newDesc.trim(),
                                    coverUri = newCoverUri,
                                    updatedAt = System.currentTimeMillis()
                                )
                                repository.saveLocalCollection(entity, listOf(recipeId.toString()))
                                collections = repository.getAllLocalCollections().first()
                                selectedCollectionIds = selectedCollectionIds + newId
                                showCreateDialog = false
                            }
                        }
                    }
                ) {
                    Text(AppLocaleManager.tr("Создать", "Create"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text(AppLocaleManager.tr("Отмена", "Cancel"))
                }
            }
        )
    }
}
