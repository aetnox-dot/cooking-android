package com.aetnox.cooking.ui.screen

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.aetnox.cooking.data.entity.IngredientEntity
import com.aetnox.cooking.data.entity.RecipeEntity
import com.aetnox.cooking.data.relation.RecipeWithDetails
import com.aetnox.cooking.domain.converter.IngredientCategoryMapper
import com.aetnox.cooking.domain.converter.UnitConverter
import com.aetnox.cooking.domain.exporter.ConsolidatedIngredient
import com.aetnox.cooking.domain.exporter.ShoppingListExporter
import com.aetnox.cooking.ui.component.AdaptiveDivider
import com.aetnox.cooking.ui.component.AdaptiveTextField
import com.aetnox.cooking.ui.component.EmptyStateView
import com.aetnox.cooking.ui.component.NDCheckbox
import com.aetnox.cooking.ui.component.NDPill
import com.aetnox.cooking.ui.component.NDProgressBar
import com.aetnox.cooking.ui.component.NDSectionTitle
import com.aetnox.cooking.ui.component.NDSquareIcon
import com.aetnox.cooking.ui.theme.AlertDialog
import com.aetnox.cooking.ui.theme.Checkbox
import com.aetnox.cooking.ui.theme.CookinCenteredScreenBox
import com.aetnox.cooking.ui.theme.IconButton
import com.aetnox.cooking.ui.theme.LocalCookinWindowLayout
import com.aetnox.cooking.ui.theme.NdTokens
import com.aetnox.cooking.ui.theme.RollingNumberText
import com.aetnox.cooking.ui.theme.TextButton
import com.aetnox.cooking.ui.theme.cookinAnimateItem
import com.aetnox.cooking.ui.theme.cookinSpringPopIn
import com.aetnox.cooking.ui.theme.expressivePress
import com.aetnox.cooking.ui.theme.isNothingTheme
import com.aetnox.cooking.ui.util.AppLocaleManager
import com.aetnox.cooking.ui.util.CartManager
import com.aetnox.cooking.ui.util.CustomCartItem
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlin.math.abs

private enum class CartViewMode {
    BY_RECIPES,
    BY_PRODUCTS
}

@Composable
fun ShoppingListTab(
    recipes: List<RecipeWithDetails>,
    onCartToggle: (Long) -> Unit,
    onClearCart: () -> Unit,
    onOpenRecipe: (Long, String?) -> Unit,
    onStartCooking: (Long, String?) -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val windowLayout = LocalCookinWindowLayout.current

    LaunchedEffect(Unit) {
        CartManager.init(context)
    }

    var viewMode by rememberSaveable { mutableStateOf(CartViewMode.BY_RECIPES) }
    var customInputText by rememberSaveable { mutableStateOf("") }
    var showClearConfirmDialog by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showCompletedProducts by rememberSaveable { mutableStateOf(false) }
    val collapsedRecipeIds = remember { mutableStateMapOf<Long, Boolean>() }

    val cartRecipes = remember(recipes) {
        recipes.filter { it.recipe.isInCart }
    }
    val checkedKeysSnapshot = CartManager.checkedKeys.toMap()
    val recipeServingsMap = CartManager.recipeServings.toMap()
    val customItems = CartManager.customItems.value

    val consolidatedProducts = remember(cartRecipes, recipeServingsMap) {
        ShoppingListExporter.consolidateIngredients(
            recipes = cartRecipes,
            recipeServingsMap = recipeServingsMap
        )
    }
    val activeProducts = remember(consolidatedProducts, checkedKeysSnapshot) {
        consolidatedProducts.filter { item ->
            item.sources.isEmpty() || item.sources.any { checkedKeysSnapshot[it.itemKey] != true }
        }
    }
    val completedProducts = remember(consolidatedProducts, checkedKeysSnapshot) {
        consolidatedProducts.filter { item ->
            item.sources.isNotEmpty() && item.sources.all { checkedKeysSnapshot[it.itemKey] == true }
        }
    }

    val totalIngredientsCount = remember(cartRecipes) {
        cartRecipes.sumOf { r -> r.ingredients.count { it.name.isNotBlank() } }
    }
    val checkedIngredientsCount = remember(cartRecipes, checkedKeysSnapshot) {
        cartRecipes.sumOf { r ->
            r.ingredients.count { ing ->
                ing.name.isNotBlank() &&
                    checkedKeysSnapshot[CartManager.ingredientKey(r.recipe.id, ing.id, ing.name)] == true
            }
        }
    }
    val checkedCustomCount = customItems.count { it.isChecked }
    val totalItemsCount = totalIngredientsCount + customItems.size
    val checkedTotalCount = checkedIngredientsCount + checkedCustomCount
    val progress = if (totalItemsCount > 0) checkedTotalCount.toFloat() / totalItemsCount else 0f

    val readyRecipes = remember(cartRecipes, checkedKeysSnapshot) {
        cartRecipes.filter { r ->
            val validIngs = r.ingredients.filter { it.name.isNotBlank() }
            validIngs.isNotEmpty() && validIngs.all { ing ->
                checkedKeysSnapshot[CartManager.ingredientKey(r.recipe.id, ing.id, ing.name)] == true
            }
        }
    }
    val allRecipesReady = remember(cartRecipes, checkedKeysSnapshot) {
        cartRecipes.isNotEmpty() && cartRecipes.all { r ->
            val validIngs = r.ingredients.filter { it.name.isNotBlank() }
            validIngs.isEmpty() || validIngs.all { ing ->
                checkedKeysSnapshot[CartManager.ingredientKey(r.recipe.id, ing.id, ing.name)] == true
            }
        }
    }

    val shoppingText = remember(viewMode, cartRecipes, recipeServingsMap, checkedKeysSnapshot, customItems) {
        if (viewMode == CartViewMode.BY_RECIPES) {
            ShoppingListExporter.generateRecipeGroupedShoppingListText(
                recipes = cartRecipes,
                recipeServingsMap = recipeServingsMap,
                checkedKeys = checkedKeysSnapshot.keys,
                customItems = customItems
            )
        } else {
            ShoppingListExporter.generateShoppingListText(
                recipes = cartRecipes,
                recipeServingsMap = recipeServingsMap,
                checkedKeys = checkedKeysSnapshot.keys,
                customItems = customItems
            )
        }
    }

    val bottomContentPadding = if (windowLayout.useNavRail) 24.dp else 108.dp
    val hasAnyContent = cartRecipes.isNotEmpty() || customItems.isNotEmpty()

    val onCopyList = {
        clipboardManager.setText(AnnotatedString(shoppingText))
        Toast.makeText(
            context,
            AppLocaleManager.tr("Список покупок скопирован", "Shopping list copied"),
            Toast.LENGTH_SHORT
        ).show()
    }
    val onShareList = {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shoppingText)
        }
        context.startActivity(
            Intent.createChooser(
                sendIntent,
                AppLocaleManager.tr("Отправить список покупок", "Share shopping list")
            )
        )
    }

    if (windowLayout.isTwoPane && hasAnyContent) {
        val leftListState = rememberLazyListState()
        val rightListState = rememberLazyListState()

        Row(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .padding(horizontal = NdTokens.ScreenPadding),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(0.38f)
                    .fillMaxHeight()
            ) {
                CartHeader(
                    hasAnyContent = hasAnyContent,
                    hasCheckedItems = checkedTotalCount > 0,
                    showOverflowMenu = showOverflowMenu,
                    onToggleOverflow = { showOverflowMenu = it },
                    onCopy = onCopyList,
                    onShare = onShareList,
                    onClearChecks = { CartManager.clearCheckedKeys(context) },
                    onRequestClearAll = { showClearConfirmDialog = true }
                )

                if (totalItemsCount > 0) {
                    CartProgressBar(
                        checkedCount = checkedTotalCount,
                        totalCount = totalItemsCount,
                        progress = progress,
                        readyRecipesCount = readyRecipes.size
                    )
                }

                if (cartRecipes.isNotEmpty()) {
                    CartViewModeSwitcher(
                        selectedMode = viewMode,
                        onSelectMode = { viewMode = it },
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }

                LazyColumn(
                    state = leftListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(top = 4.dp, bottom = bottomContentPadding)
                ) {
                    if (allRecipesReady) {
                        item(key = "all_ready_2p") {
                            AllReadyToCookBanner(
                                recipes = cartRecipes,
                                onStartCooking = onStartCooking,
                                modifier = cookinAnimateItem().cookinSpringPopIn()
                            )
                        }
                    }

                    item(key = "custom_card_2p") {
                        CustomItemsCard(
                            customItems = customItems,
                            inputText = customInputText,
                            onInputChange = { customInputText = it },
                            onAddCustom = {
                                CartManager.addCustomItem(context, customInputText)
                                customInputText = ""
                            },
                            onToggleCustom = { CartManager.toggleCustomItem(context, it) },
                            onRemoveCustom = { CartManager.removeCustomItem(context, it) }
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = viewMode,
                modifier = Modifier
                    .weight(0.62f)
                    .fillMaxHeight(),
                transitionSpec = {
                    val forward = targetState.ordinal > initialState.ordinal
                    val slideIn = slideInHorizontally(animationSpec = tween(260)) { if (forward) it / 4 else -it / 4 }
                    val slideOut = slideOutHorizontally(animationSpec = tween(200)) { if (forward) -it / 4 else it / 4 }
                    (slideIn + fadeIn(tween(240))) togetherWith (slideOut + fadeOut(tween(180)))
                },
                label = "cartMode2Pane"
            ) { mode ->
                LazyColumn(
                    state = rightListState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(top = 8.dp, bottom = bottomContentPadding)
                ) {
                    if (mode == CartViewMode.BY_RECIPES) {
                        items(cartRecipes, key = { "cart_2p_${it.recipe.id}" }) { item ->
                            val recipeId = item.recipe.id
                            val isCollapsed = collapsedRecipeIds[recipeId] == true
                            CartRecipeCard(
                                recipeWithDetails = item,
                                currentServings = CartManager.getRecipeServings(recipeId, item.recipe.baseServings),
                                checkedKeys = checkedKeysSnapshot,
                                isCollapsed = isCollapsed,
                                onToggleCollapse = { collapsedRecipeIds[recipeId] = !isCollapsed },
                                onOpenRecipe = { onOpenRecipe(recipeId, item.recipe.title) },
                                onStartCooking = { onStartCooking(recipeId, item.recipe.title) },
                                onServingsChange = { CartManager.setRecipeServings(context, recipeId, it) },
                                onRemoveFromCart = {
                                    CartManager.clearRecipeState(context, recipeId)
                                    onCartToggle(recipeId)
                                },
                                onToggleIngredient = { key -> CartManager.toggleCheckedKey(context, key) },
                                onToggleAllIngredients = { keys, markChecked ->
                                    CartManager.setKeysChecked(context, keys, markChecked)
                                },
                                modifier = cookinAnimateItem()
                            )
                        }
                    } else {
                        val groupedActive = sortProductGroups(activeProducts.groupBy { it.groupName })
                        groupedActive.forEach { (groupName, list) ->
                            val sortedList = list.sortedBy { it.name }
                            item(key = "prod_grp_2p_$groupName") {
                                Text(
                                    text = groupName,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = cookinAnimateItem().padding(top = 4.dp, start = 2.dp)
                                )
                            }
                            items(sortedList, key = { "prod_act_2p_${it.key}" }) { item ->
                                ConsolidatedProductRow(
                                    item = item,
                                    checkedKeys = checkedKeysSnapshot,
                                    allChecked = false,
                                    onToggleAll = {
                                        val keys = item.sources.map { it.itemKey }
                                        CartManager.setKeysChecked(context, keys, true)
                                    },
                                    modifier = cookinAnimateItem()
                                )
                            }
                        }

                        if (completedProducts.isNotEmpty()) {
                            item(key = "prod_comp_hdr_2p") {
                                CompletedProductsAccordionHeader(
                                    count = completedProducts.size,
                                    expanded = showCompletedProducts,
                                    onToggle = { showCompletedProducts = !showCompletedProducts }
                                )
                            }
                            if (showCompletedProducts) {
                                items(completedProducts, key = { "prod_comp_2p_${it.key}" }) { item ->
                                    ConsolidatedProductRow(
                                        item = item,
                                        checkedKeys = checkedKeysSnapshot,
                                        allChecked = true,
                                        onToggleAll = {
                                            val keys = item.sources.map { it.itemKey }
                                            CartManager.setKeysChecked(context, keys, false)
                                        },
                                        modifier = cookinAnimateItem()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    } else {
        CookinCenteredScreenBox(maxWidth = 760.dp) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .padding(horizontal = NdTokens.ScreenPadding)
            ) {
                CartHeader(
                    hasAnyContent = hasAnyContent,
                    hasCheckedItems = checkedTotalCount > 0,
                    showOverflowMenu = showOverflowMenu,
                    onToggleOverflow = { showOverflowMenu = it },
                    onCopy = onCopyList,
                    onShare = onShareList,
                    onClearChecks = { CartManager.clearCheckedKeys(context) },
                    onRequestClearAll = { showClearConfirmDialog = true }
                )

                if (totalItemsCount > 0) {
                    CartProgressBar(
                        checkedCount = checkedTotalCount,
                        totalCount = totalItemsCount,
                        progress = progress,
                        readyRecipesCount = readyRecipes.size
                    )
                }

                if (cartRecipes.isNotEmpty()) {
                    CartViewModeSwitcher(
                        selectedMode = viewMode,
                        onSelectMode = { viewMode = it },
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }

                if (!hasAnyContent) {
                    CartEmptyState(
                        customInputText = customInputText,
                        onCustomInputChange = { customInputText = it },
                        onAddCustom = {
                            CartManager.addCustomItem(context, customInputText)
                            customInputText = ""
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(bottom = bottomContentPadding)
                    )
                } else {
                    AnimatedContent(
                        targetState = viewMode,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        transitionSpec = {
                            val forward = targetState.ordinal > initialState.ordinal
                            val slideIn = slideInHorizontally(animationSpec = tween(260)) { if (forward) it / 4 else -it / 4 }
                            val slideOut = slideOutHorizontally(animationSpec = tween(200)) { if (forward) -it / 4 else it / 4 }
                            (slideIn + fadeIn(tween(240))) togetherWith (slideOut + fadeOut(tween(180)))
                        },
                        label = "cartMode1Pane"
                    ) { mode ->
                    LazyColumn(
                        state = rememberLazyListState(),
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(top = 4.dp, bottom = bottomContentPadding)
                    ) {
                        if (allRecipesReady) {
                            item(key = "all_ready_1p") {
                                AllReadyToCookBanner(
                                    recipes = cartRecipes,
                                    onStartCooking = onStartCooking,
                                    modifier = cookinAnimateItem().cookinSpringPopIn()
                                )
                            }
                        }

                        // Размещаем "Свои покупки" сверху перед длинным списком рецептов и снабжаем
                        // BringIntoViewRequester + imePadding, чтобы клавиатура никогда не закрывала ввод.
                        item(key = "custom_card_1p") {
                            CustomItemsCard(
                                customItems = customItems,
                                inputText = customInputText,
                                onInputChange = { customInputText = it },
                                onAddCustom = {
                                    CartManager.addCustomItem(context, customInputText)
                                    customInputText = ""
                                },
                                onToggleCustom = { CartManager.toggleCustomItem(context, it) },
                                onRemoveCustom = { CartManager.removeCustomItem(context, it) }
                            )
                        }

                        if (mode == CartViewMode.BY_RECIPES) {
                            items(cartRecipes, key = { "cart_1p_${it.recipe.id}" }) { item ->
                                val recipeId = item.recipe.id
                                val isCollapsed = collapsedRecipeIds[recipeId] == true
                                CartRecipeCard(
                                    recipeWithDetails = item,
                                    currentServings = CartManager.getRecipeServings(recipeId, item.recipe.baseServings),
                                    checkedKeys = checkedKeysSnapshot,
                                    isCollapsed = isCollapsed,
                                    onToggleCollapse = { collapsedRecipeIds[recipeId] = !isCollapsed },
                                    onOpenRecipe = { onOpenRecipe(recipeId, item.recipe.title) },
                                    onStartCooking = { onStartCooking(recipeId, item.recipe.title) },
                                    onServingsChange = { CartManager.setRecipeServings(context, recipeId, it) },
                                    onRemoveFromCart = {
                                        CartManager.clearRecipeState(context, recipeId)
                                        onCartToggle(recipeId)
                                    },
                                    onToggleIngredient = { key -> CartManager.toggleCheckedKey(context, key) },
                                    onToggleAllIngredients = { keys, markChecked ->
                                        CartManager.setKeysChecked(context, keys, markChecked)
                                    },
                                    modifier = cookinAnimateItem()
                                )
                            }
                        } else {
                            val groupedActive = sortProductGroups(activeProducts.groupBy { it.groupName })
                            groupedActive.forEach { (groupName, list) ->
                                val sortedList = list.sortedBy { it.name }
                                item(key = "prod_grp_1p_$groupName") {
                                    Text(
                                        text = groupName,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = cookinAnimateItem().padding(top = 4.dp, start = 2.dp)
                                    )
                                }
                                items(sortedList, key = { "prod_act_1p_${it.key}" }) { item ->
                                    ConsolidatedProductRow(
                                        item = item,
                                        checkedKeys = checkedKeysSnapshot,
                                        allChecked = false,
                                        onToggleAll = {
                                            val keys = item.sources.map { it.itemKey }
                                            CartManager.setKeysChecked(context, keys, true)
                                        },
                                        modifier = cookinAnimateItem()
                                    )
                                }
                            }

                            if (completedProducts.isNotEmpty()) {
                                item(key = "prod_comp_hdr_1p") {
                                    CompletedProductsAccordionHeader(
                                        count = completedProducts.size,
                                        expanded = showCompletedProducts,
                                        onToggle = { showCompletedProducts = !showCompletedProducts }
                                    )
                                }
                                if (showCompletedProducts) {
                                    items(completedProducts, key = { "prod_comp_1p_${it.key}" }) { item ->
                                        ConsolidatedProductRow(
                                            item = item,
                                            checkedKeys = checkedKeysSnapshot,
                                            allChecked = true,
                                            onToggleAll = {
                                                val keys = item.sources.map { it.itemKey }
                                                CartManager.setKeysChecked(context, keys, false)
                                            },
                                            modifier = cookinAnimateItem()
                                        )
                                    }
                                }
                            }
                        }
                    }
                    }
                }
            }
        }
    }

    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            title = {
                Text(AppLocaleManager.tr("Очистить корзину?", "Clear cart?"))
            },
            text = {
                Text(
                    AppLocaleManager.tr(
                        "Все рецепты, отметки и свои покупки будут удалены из списка.",
                        "All recipes, checkmarks, and custom items will be removed from the list."
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirmDialog = false
                        CartManager.clearAll(context)
                        onClearCart()
                    }
                ) {
                    Text(
                        text = AppLocaleManager.tr("Очистить", "Clear"),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) {
                    Text(AppLocaleManager.tr("Отмена", "Cancel"))
                }
            }
        )
    }
}

@Composable
private fun CartHeader(
    hasAnyContent: Boolean,
    hasCheckedItems: Boolean,
    showOverflowMenu: Boolean,
    onToggleOverflow: (Boolean) -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onClearChecks: () -> Unit,
    onRequestClearAll: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NDSectionTitle(
            title = AppLocaleManager.tr("Корзина", "Cart"),
            fillWidth = false,
            modifier = Modifier.weight(1f)
        )

        if (hasAnyContent) {
            Spacer(modifier = Modifier.width(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NDPill(
                    text = AppLocaleManager.tr("Поделиться", "Share"),
                    icon = Icons.Default.Share,
                    small = true,
                    onClick = onShare
                )

                Box {
                    NDSquareIcon(
                        icon = Icons.Default.MoreVert,
                        contentDescription = AppLocaleManager.tr("Действия со списком", "List actions"),
                        size = 36.dp,
                        cornerRadius = 10.dp,
                        onClick = { onToggleOverflow(true) }
                    )

                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { onToggleOverflow(false) }
                    ) {
                        DropdownMenuItem(
                            text = { Text(AppLocaleManager.tr("Скопировать список", "Copy list")) },
                            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                            onClick = {
                                onToggleOverflow(false)
                                onCopy()
                            }
                        )
                        if (hasCheckedItems) {
                            DropdownMenuItem(
                                text = { Text(AppLocaleManager.tr("Сбросить галочки", "Clear checks")) },
                                leadingIcon = { Icon(Icons.Default.RestartAlt, contentDescription = null) },
                                onClick = {
                                    onToggleOverflow(false)
                                    onClearChecks()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = AppLocaleManager.tr("Очистить корзину", "Clear cart"),
                                    color = MaterialTheme.colorScheme.error
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = {
                                onToggleOverflow(false)
                                onRequestClearAll()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CartViewModeSwitcher(
    selectedMode: CartViewMode,
    onSelectMode: (CartViewMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val nothing = isNothingTheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (nothing) 0.9f else 0.5f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CartModePillItem(
                label = AppLocaleManager.tr("По рецептам", "By recipes"),
                selected = selectedMode == CartViewMode.BY_RECIPES,
                onClick = { onSelectMode(CartViewMode.BY_RECIPES) },
                modifier = Modifier.weight(1f)
            )
            CartModePillItem(
                label = AppLocaleManager.tr("По продуктам", "By products"),
                selected = selectedMode == CartViewMode.BY_PRODUCTS,
                onClick = { onSelectMode(CartViewMode.BY_PRODUCTS) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun CartModePillItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = tween(220),
        label = "cartModeBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(220),
        label = "cartModeFg"
    )

    Surface(
        modifier = modifier
            .clip(CircleShape)
            .expressivePress(pressedScale = 0.97f)
            .clickable { onClick() },
        shape = CircleShape,
        color = bgColor
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CartProgressBar(
    checkedCount: Int,
    totalCount: Int,
    progress: Float,
    readyRecipesCount: Int
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = AppLocaleManager.tr(
                    "Собрано $checkedCount из $totalCount",
                    "Collected $checkedCount of $totalCount"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (readyRecipesCount > 0) {
                    Text(
                        text = AppLocaleManager.tr(
                            "Готово блюд: $readyRecipesCount",
                            "Dishes ready: $readyRecipesCount"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (progress >= 1f) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
            }
        }

        NDProgressBar(progress = progress)
    }
}

@Composable
private fun CartEmptyState(
    customInputText: String,
    onCustomInputChange: (String) -> Unit,
    onAddCustom: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        EmptyStateView(
            icon = Icons.Outlined.ShoppingCart,
            title = AppLocaleManager.tr("Корзина пуста", "Cart is empty"),
            description = AppLocaleManager.tr(
                "Нажимайте на значок корзины на карточках рецептов, чтобы собрать список продуктов и перейти к готовке, или запишите свои покупки ниже.",
                "Tap the cart icon on recipe cards to gather ingredients and jump into cooking, or jot down custom items below."
            )
        )

        Spacer(modifier = Modifier.height(16.dp))

        Surface(
            shape = RoundedCornerShape(NdTokens.CardRadius),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = if (isNothingTheme) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = AppLocaleManager.tr("Свои покупки", "Custom Purchases"),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                CustomQuickAddRow(
                    inputText = customInputText,
                    onInputChange = onCustomInputChange,
                    onAdd = onAddCustom
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConsolidatedProductRow(
    item: ConsolidatedIngredient,
    checkedKeys: Map<String, Boolean>,
    allChecked: Boolean,
    onToggleAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val formattedAmt = UnitConverter.formatAmount(item.totalAmount, item.unit)
    val displayUnit = UnitConverter.formatUnitForDisplay(item.unit)
    val amountText = when {
        formattedAmt.isEmpty() || item.totalAmount <= 0.0 -> ""
        displayUnit.isNotBlank() -> "$formattedAmt $displayUnit"
        else -> formattedAmt
    }

    val rowBg = if (allChecked) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val titleColor = if (allChecked) {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val decoration = if (allChecked) TextDecoration.LineThrough else TextDecoration.None

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .expressivePress(pressedScale = 0.98f)
            .clickable { onToggleAll() },
        shape = RoundedCornerShape(16.dp),
        color = rowBg,
        border = if (isNothingTheme && !allChecked) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        } else null
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isNothingTheme) {
                    NDCheckbox(checked = allChecked, onCheckedChange = onToggleAll)
                } else {
                    Checkbox(
                        checked = allChecked,
                        onCheckedChange = { onToggleAll() }
                    )
                }

                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (allChecked) FontWeight.Normal else FontWeight.SemiBold,
                    color = titleColor,
                    textDecoration = decoration,
                    modifier = Modifier.weight(1f)
                )

                if (amountText.isNotEmpty()) {
                    Text(
                        text = amountText,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = if (allChecked) {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        textDecoration = decoration
                    )
                }
            }

            if (item.sources.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.padding(start = 34.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    item.sources.forEach { src ->
                        val srcChecked = checkedKeys[src.itemKey] == true
                        val srcAmt = UnitConverter.formatAmount(src.amount, src.unit)
                        val srcUnit = UnitConverter.formatUnitForDisplay(src.unit)
                        val qtyPart = when {
                            srcAmt.isEmpty() || src.amount <= 0.0 -> ""
                            srcUnit.isNotBlank() -> "$srcAmt $srcUnit"
                            else -> srcAmt
                        }
                        val label = buildString {
                            append(src.recipeTitle)
                            if (qtyPart.isNotEmpty()) append(": ").append(qtyPart)
                            if (src.note.isNotBlank()) append(" · ").append(src.note)
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (srcChecked) 0.45f else 0.9f),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (srcChecked) 0.3f else 0.55f)
                            )
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (srcChecked) 0.5f else 1f),
                                textDecoration = if (srcChecked) TextDecoration.LineThrough else TextDecoration.None,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompletedProductsAccordionHeader(
    count: Int,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onToggle() },
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = AppLocaleManager.tr("Уже куплено ($count)", "Already purchased ($count)"),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AllReadyToCookBanner(
    recipes: List<RecipeWithDetails>,
    onStartCooking: (Long, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val nothing = isNothingTheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(NdTokens.CardRadius),
        color = if (nothing) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.primary.copy(alpha = if (nothing) 0.7f else 0.35f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Restaurant,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AppLocaleManager.tr(
                            "Всё собрано — пора готовить!",
                            "All set — time to cook!"
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val subtitle = if (recipes.size == 1) {
                        recipes.first().recipe.title
                    } else {
                        AppLocaleManager.tr(
                            "Выберите блюдо для старта",
                            "Pick a dish to start cooking"
                        )
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (recipes.size == 1) {
                val single = recipes.first().recipe
                NDPill(
                    text = AppLocaleManager.tr("Начать готовить", "Start cooking"),
                    icon = Icons.Default.PlayArrow,
                    filled = true,
                    onClick = { onStartCooking(single.id, single.title) },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(recipes, key = { "ready_cook_${it.recipe.id}" }) { item ->
                        NDPill(
                            text = item.recipe.title,
                            icon = Icons.Default.PlayArrow,
                            filled = true,
                            small = true,
                            onClick = { onStartCooking(item.recipe.id, item.recipe.title) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CartRecipeCard(
    recipeWithDetails: RecipeWithDetails,
    currentServings: Double,
    checkedKeys: Map<String, Boolean>,
    isCollapsed: Boolean,
    onToggleCollapse: () -> Unit,
    onOpenRecipe: () -> Unit,
    onStartCooking: () -> Unit,
    onServingsChange: (Double) -> Unit,
    onRemoveFromCart: () -> Unit,
    onToggleIngredient: (String) -> Unit,
    onToggleAllIngredients: (List<String>, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val recipe = recipeWithDetails.recipe
    val nothing = isNothingTheme

    val validIngredients = remember(recipeWithDetails.ingredients) {
        recipeWithDetails.ingredients
            .filter { it.name.isNotBlank() }
            .sortedBy { it.orderIndex }
    }
    val multiplier = remember(recipe.baseServings, currentServings) {
        if (recipe.baseServings > 0 && currentServings > 0) currentServings / recipe.baseServings else 1.0
    }

    val ingredientKeys = remember(recipe.id, validIngredients) {
        validIngredients.map { CartManager.ingredientKey(recipe.id, it.id, it.name) }
    }
    val checkedCount = remember(ingredientKeys, checkedKeys) {
        ingredientKeys.count { checkedKeys[it] == true }
    }
    val totalCount = validIngredients.size
    val isRecipeReady = totalCount > 0 && checkedCount == totalCount

    val activeIngredients = remember(validIngredients, checkedKeys) {
        validIngredients.filter { ing ->
            checkedKeys[CartManager.ingredientKey(recipe.id, ing.id, ing.name)] != true
        }
    }
    val completedIngredients = remember(validIngredients, checkedKeys) {
        validIngredients.filter { ing ->
            checkedKeys[CartManager.ingredientKey(recipe.id, ing.id, ing.name)] == true
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(NdTokens.CardRadius),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = when {
            isRecipeReady -> BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
            nothing -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            else -> null
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOpenRecipe() }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RecipeMiniThumbnail(recipe = recipe, sizeDp = 46)

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = recipe.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val statusText = when {
                            totalCount == 0 -> AppLocaleManager.tr("Нет ингредиентов", "No ingredients")
                            isRecipeReady -> AppLocaleManager.tr(
                                "Готово к готовке ($totalCount/$totalCount)",
                                "Ready to cook ($totalCount/$totalCount)"
                            )
                            else -> AppLocaleManager.tr(
                                "Собрано $checkedCount из $totalCount",
                                "Collected $checkedCount of $totalCount"
                            )
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isRecipeReady) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isRecipeReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(
                    onClick = onToggleCollapse,
                    modifier = Modifier.size(NdTokens.CompactTouch)
                ) {
                    Icon(
                        imageVector = if (isCollapsed) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                        contentDescription = AppLocaleManager.tr("Свернуть или развернуть", "Collapse or expand"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onRemoveFromCart,
                    modifier = Modifier.size(NdTokens.CompactTouch)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = AppLocaleManager.tr("Удалить из корзины", "Remove from cart"),
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ServingsStepperPill(
                    servings = currentServings,
                    yieldUnit = recipe.yieldUnit,
                    onServingsChange = onServingsChange
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (totalCount > 0) {
                        TextButton(
                            onClick = { onToggleAllIngredients(ingredientKeys, !isRecipeReady) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (isRecipeReady) {
                                    AppLocaleManager.tr("Снять все", "Uncheck all")
                                } else {
                                    AppLocaleManager.tr("Отметить все", "Check all")
                                },
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }

                    if (!isRecipeReady) {
                        NDPill(
                            text = AppLocaleManager.tr("Готовить", "Cook"),
                            icon = Icons.Default.PlayArrow,
                            small = true,
                            filled = false,
                            onClick = onStartCooking
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = !isCollapsed && totalCount > 0,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AdaptiveDivider(modifier = Modifier.fillMaxWidth())

                    val hasMeaningfulGroups = remember(activeIngredients) {
                        activeIngredients.any { IngredientCategoryMapper.isMeaningfulGroup(it.groupName) }
                    }

                    if (hasMeaningfulGroups) {
                        val grouped = activeIngredients.groupBy {
                            if (IngredientCategoryMapper.isMeaningfulGroup(it.groupName)) it.groupName.trim() else ""
                        }
                        grouped.forEach { (groupName, groupItems) ->
                            if (groupName.isNotBlank()) {
                                Text(
                                    text = groupName,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                                )
                            }
                            groupItems.forEach { ing ->
                                val key = CartManager.ingredientKey(recipe.id, ing.id, ing.name)
                                CartIngredientRow(
                                    ingredient = ing,
                                    scaledAmount = ing.amount * multiplier,
                                    checked = false,
                                    onToggle = { onToggleIngredient(key) }
                                )
                            }
                        }
                    } else {
                        activeIngredients.forEach { ing ->
                            val key = CartManager.ingredientKey(recipe.id, ing.id, ing.name)
                            CartIngredientRow(
                                ingredient = ing,
                                scaledAmount = ing.amount * multiplier,
                                checked = false,
                                onToggle = { onToggleIngredient(key) }
                            )
                        }
                    }

                    if (completedIngredients.isNotEmpty()) {
                        if (activeIngredients.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(2.dp))
                        }
                        completedIngredients.forEach { ing ->
                            val key = CartManager.ingredientKey(recipe.id, ing.id, ing.name)
                            CartIngredientRow(
                                ingredient = ing,
                                scaledAmount = ing.amount * multiplier,
                                checked = true,
                                onToggle = { onToggleIngredient(key) }
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isRecipeReady,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = AppLocaleManager.tr("Все продукты собраны", "All ingredients ready"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        NDPill(
                            text = AppLocaleManager.tr("Готовить", "Cook"),
                            icon = Icons.Default.PlayArrow,
                            filled = true,
                            small = true,
                            onClick = onStartCooking
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CartIngredientRow(
    ingredient: IngredientEntity,
    scaledAmount: Double,
    checked: Boolean,
    onToggle: () -> Unit
) {
    val unit = ingredient.selectedUnit.ifBlank { ingredient.unit }
    val formattedAmt = UnitConverter.formatAmount(scaledAmount, unit)
    val displayUnit = UnitConverter.formatUnitForDisplay(unit)
    val amountText = when {
        formattedAmt.isEmpty() || scaledAmount <= 0.0 -> ""
        displayUnit.isNotBlank() -> "$formattedAmt $displayUnit"
        else -> formattedAmt
    }

    val rowBg = if (checked) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val textColor = if (checked) {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val decoration = if (checked) TextDecoration.LineThrough else TextDecoration.None

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .expressivePress(pressedScale = 0.98f)
            .clickable { onToggle() },
        shape = RoundedCornerShape(12.dp),
        color = rowBg,
        border = if (isNothingTheme && !checked) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
        } else null
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isNothingTheme) {
                NDCheckbox(checked = checked, onCheckedChange = onToggle)
            } else {
                Checkbox(
                    checked = checked,
                    onCheckedChange = { onToggle() }
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = ingredient.name.trim(),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (checked) FontWeight.Normal else FontWeight.Medium,
                    color = textColor,
                    textDecoration = decoration
                )
                if (ingredient.note.isNotBlank() && !checked) {
                    Text(
                        text = ingredient.note,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }

            if (amountText.isNotEmpty()) {
                Text(
                    text = amountText,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = if (checked) {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    textDecoration = decoration
                )
            }
        }
    }
}

@Composable
private fun ServingsStepperPill(
    servings: Double,
    yieldUnit: String,
    onServingsChange: (Double) -> Unit
) {
    val displayAmount = UnitConverter.formatAmount(servings, yieldUnit)
    val displayUnit = UnitConverter.formatUnitForDisplay(yieldUnit)
    val label = if (displayUnit.isNotBlank()) "$displayAmount $displayUnit" else displayAmount

    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
            IconButton(
                onClick = {
                    val step = if (abs(servings - servings.toInt()) > 0.01 || servings <= 1.0) 0.5 else 1.0
                    val prev = (servings - step).coerceAtLeast(0.5)
                    onServingsChange(prev)
                },
                enabled = servings > 0.5,
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Remove,
                    contentDescription = AppLocaleManager.tr("Уменьшить порции", "Decrease servings"),
                    modifier = Modifier.size(16.dp)
                )
            }

            RollingNumberText(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 6.dp)
            )

            IconButton(
                onClick = {
                    val next = if (servings < 1.0) 1.0 else servings + 1.0
                    onServingsChange(next)
                },
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = AppLocaleManager.tr("Увеличить порции", "Increase servings"),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun CustomItemsCard(
    customItems: List<CustomCartItem>,
    inputText: String,
    onInputChange: (String) -> Unit,
    onAddCustom: () -> Unit,
    onToggleCustom: (String) -> Unit,
    onRemoveCustom: (String) -> Unit
) {
    val activeItems = remember(customItems) { customItems.filter { !it.isChecked } }
    val completedItems = remember(customItems) { customItems.filter { it.isChecked } }
    val checkedCount = completedItems.size

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(NdTokens.CardRadius),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = if (isNothingTheme) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = AppLocaleManager.tr("Свои покупки", "Custom Purchases"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (customItems.isNotEmpty()) {
                    Text(
                        text = "$checkedCount/${customItems.size}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            CustomQuickAddRow(
                inputText = inputText,
                onInputChange = onInputChange,
                onAdd = onAddCustom
            )

            if (activeItems.isNotEmpty() || completedItems.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    activeItems.forEach { item ->
                        CustomCartItemRow(
                            item = item,
                            onToggle = { onToggleCustom(item.id) },
                            onRemove = { onRemoveCustom(item.id) }
                        )
                    }
                    completedItems.forEach { item ->
                        CustomCartItemRow(
                            item = item,
                            onToggle = { onToggleCustom(item.id) },
                            onRemove = { onRemoveCustom(item.id) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CustomQuickAddRow(
    inputText: String,
    onInputChange: (String) -> Unit,
    onAdd: () -> Unit
) {
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val coroutineScope = rememberCoroutineScope()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringIntoViewRequester),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AdaptiveTextField(
            value = inputText,
            onValueChange = onInputChange,
            placeholder = {
                Text(AppLocaleManager.tr("Добавить товар (напр. салфетки)", "Add item (e.g. napkins)"))
            },
            modifier = Modifier
                .weight(1f)
                .onFocusChanged { focusState ->
                    if (focusState.isFocused) {
                        coroutineScope.launch {
                            bringIntoViewRequester.bringIntoView()
                        }
                    }
                },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = { if (inputText.isNotBlank()) onAdd() }
            )
        )
        NDSquareIcon(
            icon = Icons.Default.Add,
            contentDescription = AppLocaleManager.tr("Добавить", "Add"),
            enabled = inputText.isNotBlank(),
            accent = inputText.isNotBlank(),
            size = 44.dp,
            cornerRadius = 12.dp,
            onClick = { if (inputText.isNotBlank()) onAdd() }
        )
    }
}

@Composable
private fun CustomCartItemRow(
    item: CustomCartItem,
    onToggle: () -> Unit,
    onRemove: () -> Unit
) {
    val checked = item.isChecked
    val rowBg = if (checked) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val textColor = if (checked) {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val decoration = if (checked) TextDecoration.LineThrough else TextDecoration.None

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .expressivePress(pressedScale = 0.98f)
            .clickable { onToggle() },
        shape = RoundedCornerShape(12.dp),
        color = rowBg,
        border = if (isNothingTheme && !checked) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
        } else null
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isNothingTheme) {
                NDCheckbox(checked = checked, onCheckedChange = onToggle)
            } else {
                Checkbox(
                    checked = checked,
                    onCheckedChange = { onToggle() }
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = textColor,
                    textDecoration = decoration
                )
                if (item.quantity.isNotBlank()) {
                    Text(
                        text = item.quantity,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                        textDecoration = decoration
                    )
                }
            }

            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(NdTokens.CompactTouch)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = AppLocaleManager.tr("Удалить", "Remove"),
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}

@Composable
private fun RecipeMiniThumbnail(
    recipe: RecipeEntity,
    sizeDp: Int
) {
    val context = LocalContext.current
    val coverUri = remember(recipe.imageUrisJson) {
        if (recipe.imageUrisJson.isBlank() || recipe.imageUrisJson == "[]") null
        else runCatching { Json.decodeFromString<List<String>>(recipe.imageUrisJson).firstOrNull() }.getOrNull()
    }
    val shape = RoundedCornerShape(12.dp)

    if (!coverUri.isNullOrBlank()) {
        val placeholderColor = MaterialTheme.colorScheme.surfaceContainerHigh
        val placeholderPainter = remember(placeholderColor) { ColorPainter(placeholderColor) }
        val request = remember(coverUri, context) {
            ImageRequest.Builder(context)
                .data(coverUri)
                .size(160, 160)
                .precision(Precision.INEXACT)
                .crossfade(120)
                .allowRgb565(true)
                .build()
        }
        AsyncImage(
            model = request,
            placeholder = placeholderPainter,
            contentDescription = recipe.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(shape)
        )
    } else {
        Surface(
            shape = shape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.size(sizeDp.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.RestaurantMenu,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size((sizeDp * 0.45f).dp)
                )
            }
        }
    }
}

/** Гарантирует, что «Прочее / Other» всегда отображается в самом конце списка отделов. */
private fun sortProductGroups(
    grouped: Map<String, List<ConsolidatedIngredient>>
): List<Map.Entry<String, List<ConsolidatedIngredient>>> {
    return grouped.entries.sortedWith(
        compareBy<Map.Entry<String, List<ConsolidatedIngredient>>> {
            IngredientCategoryMapper.isOtherCategory(it.key)
        }.thenBy { it.key }
    )
}
