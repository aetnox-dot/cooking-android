package com.aetnox.cooking.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object NdTokens {
    // Точечный акцент Nothing Red (только для таймеров, живых индикаторов, критических статусов и 1 hero-триггера)
    val AccentRed = Color(0xFFD71921)
    val AccentRedSoft = Color(0x26D71921)

    // Радиусы (Стиль Nothing OS: карточки 24dp, вложенные блоки 16dp)
    val WidgetRadius = 24.dp   // Крупные верхнеуровневые блоки
    val CardRadius = 24.dp     // Карточки рецептов и контентные блоки
    val InnerRadius = 16.dp    // Вложенные элементы и поля ввода
    val SmallRadius = 8.dp     // Компактные бейджи/теги

    // Касания
    val MinTouch = 48.dp
    val CompactTouch = 40.dp

    // Единая сетка отступов (убрать прыгающие 14dp vs 16dp между экранами)
    val ScreenPadding = 16.dp
    val CardPadding = 16.dp
    val SectionGap = 16.dp
    val ItemGap = 10.dp
}
