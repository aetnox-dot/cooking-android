package com.aetnox.cooking.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.BorderStroke
import com.aetnox.cooking.ui.theme.isNothingTheme
import com.aetnox.cooking.ui.theme.NdTokens
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.SwapHoriz
import com.aetnox.cooking.ui.theme.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import com.aetnox.cooking.ui.theme.FilterChip
import androidx.compose.material3.Icon
import com.aetnox.cooking.ui.theme.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.aetnox.cooking.domain.converter.UnitConverter
import com.aetnox.cooking.ui.util.AppLocaleManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CulinaryConverterSheet(
    onDismissRequest: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val popularIngredients = listOf(
        "мука" to AppLocaleManager.tr("Мука", "Flour"),
        "сахар" to AppLocaleManager.tr("Сахар", "Sugar"),
        "соль" to AppLocaleManager.tr("Соль", "Salt"),
        "сливочное масло" to AppLocaleManager.tr("Сливочное масло", "Butter"),
        "растительное масло" to AppLocaleManager.tr("Растительное масло", "Veg. Oil"),
        "вода" to AppLocaleManager.tr("Вода", "Water"),
        "молоко" to AppLocaleManager.tr("Молоко", "Milk"),
        "крахмал" to AppLocaleManager.tr("Крахмал", "Starch"),
        "сухие дрожжи" to AppLocaleManager.tr("Сухие дрожжи", "Dry Yeast")
    )

    var selectedIngredientKey by rememberSaveable { mutableStateOf("мука") }
    var amountInput by rememberSaveable { mutableStateOf("1") }
    // Дефолты берём из общего списка поддерживаемых единиц (учитывает локаль)
    val supportedUnits = remember { UnitConverter.getSupportedUnits() }
    var fromUnit by rememberSaveable { mutableStateOf(supportedUnits.firstOrNull() ?: "g") }
    var toUnit by rememberSaveable { mutableStateOf(supportedUnits.getOrElse(4) { "tbsp" }) }

    val amount = amountInput.replace(',', '.').toDoubleOrNull() ?: 1.0
    val convertedAmount = UnitConverter.convertAmount(
        amount = amount,
        fromUnit = fromUnit,
        toUnit = toUnit,
        ingredientName = selectedIngredientKey
    )

    val formattedResult = UnitConverter.formatAmount(convertedAmount, toUnit)
    val displayToUnit = UnitConverter.formatUnitForDisplay(toUnit)
    val displayFromUnit = UnitConverter.formatUnitForDisplay(fromUnit)

    val densityInfo = UnitConverter.findDensity(selectedIngredientKey)

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = if (isNothingTheme) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Calculate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = AppLocaleManager.tr("Кулинарный конвертер", "Culinary Converter"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = onDismissRequest) {
                    Icon(Icons.Default.Close, contentDescription = AppLocaleManager.tr("Закрыть", "Close"))
                }
            }

            // Ingredient Selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = AppLocaleManager.tr("Продукт для расчёта плотности:", "Ingredient for density:"),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(popularIngredients) { (key, label) ->
                        FilterChip(
                            selected = selectedIngredientKey == key,
                            onClick = { selectedIngredientKey = key },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }

            // Amount & Units Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdaptiveTextField(
                    value = amountInput,
                    onValueChange = { amountInput = it },
                    label = { Text(AppLocaleManager.tr("Количество", "Amount")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                )

                // Swap Units Button
                IconButton(
                    onClick = {
                        val temp = fromUnit
                        fromUnit = toUnit
                        toUnit = temp
                    },
                    modifier = Modifier.size(42.dp)
                ) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = AppLocaleManager.tr("Поменять местами", "Swap units"))
                }
            }

            // Unit Choices
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${AppLocaleManager.tr("Из:", "From:")} $displayFromUnit",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    UnitConverter.getSupportedUnits().forEach { u ->
                        FilterChip(
                            selected = fromUnit == u,
                            onClick = { fromUnit = u },
                            label = { Text(UnitConverter.formatUnitForDisplay(u), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "${AppLocaleManager.tr("В:", "To:")} $displayToUnit",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    UnitConverter.getSupportedUnits().forEach { u ->
                        FilterChip(
                            selected = toUnit == u,
                            onClick = { toUnit = u },
                            label = { Text(UnitConverter.formatUnitForDisplay(u), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }

            // Result Display Card
            AdaptiveCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = AppLocaleManager.tr("Результат пересчёта:", "Calculated Result:"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    com.aetnox.cooking.ui.theme.RollingNumberText(
                        text = "$formattedResult $displayToUnit",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Text(
                        text = "≈ $amount $displayFromUnit → $formattedResult $displayToUnit",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (densityInfo != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = if (isNothingTheme) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null
                        ) {
                            Text(
                                text = AppLocaleManager.tr(
                                    "1 ст. л. ≈ ${densityInfo.gPerTbsp.toInt()} г • 1 ч. л. ≈ ${densityInfo.gPerTsp.toInt()} г • 1 ст. ≈ ${densityInfo.gPerCup.toInt()} г",
                                    "1 tbsp ≈ ${densityInfo.gPerTbsp.toInt()} g • 1 tsp ≈ ${densityInfo.gPerTsp.toInt()} g • 1 cup ≈ ${densityInfo.gPerCup.toInt()} g"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onDismissRequest,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                shape = CircleShape
            ) {
                Text(AppLocaleManager.tr("Готово", "Done"), fontWeight = FontWeight.Bold)
            }
        }
    }
}
