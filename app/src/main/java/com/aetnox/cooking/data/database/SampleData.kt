package com.aetnox.cooking.data.database

import com.aetnox.cooking.data.entity.IngredientEntity
import com.aetnox.cooking.data.entity.RecipeEntity
import com.aetnox.cooking.data.entity.StepEntity
import com.aetnox.cooking.ui.util.AppLocaleManager

object SampleData {

    fun createSampleRecipeData(isEnglish: Boolean = AppLocaleManager.isEnglish): SampleRecipePayload {
        if (isEnglish) {
            val recipe = RecipeEntity(
                id = 0,
                title = "🥐 Swedish Cinnamon Buns (Sample)",
                prepTimeMinutes = 90,
                cookTimeMinutes = 20,
                servingsEnabled = true,
                baseServings = 12.0,
                yieldUnit = "buns",
                status = RecipeEntity.STATUS_VERIFIED,
                rating = 5,
                postCookNote = "Better to shape them large and don't overbake in the oven",
                chefHeatingType = "Oven (top-bottom heat)",
                chefTemperature = "180 °C",
                chefTiming = "15-20 mins",
                chefReadinessSign = "Beautiful golden crust",
                notes = "For best results, all dough ingredients should be warm (around 36-38 °C) to activate the yeast. For the filling, use soft room-temperature butter rather than melted butter so it doesn't leak out during shaping.",
                rawNotes = "",
                sourceUrl = "",
                imageUrisJson = "[]",
                calories = 240.0,
                protein = 4.0,
                fat = 8.0,
                carbs = 38.0,
                updatedAt = System.currentTimeMillis()
            )

            val ingredients = listOf(
                IngredientEntity(id = 0, recipeId = 0, refId = 1, name = "Warm milk", amount = 100.0, unit = "ml", selectedUnit = "g", note = "", groupName = "For dough", orderIndex = 0),
                IngredientEntity(id = 0, recipeId = 0, refId = 2, name = "Water", amount = 140.0, unit = "ml", selectedUnit = "ml", note = "warm", groupName = "For dough", orderIndex = 1),
                IngredientEntity(id = 0, recipeId = 0, refId = 3, name = "Dry yeast", amount = 1.5, unit = "tsp", selectedUnit = "tsp", note = "", groupName = "For dough", orderIndex = 2),
                IngredientEntity(id = 0, recipeId = 0, refId = 4, name = "Sugar", amount = 4.0, unit = "tsp", selectedUnit = "tsp", note = "", groupName = "For dough", orderIndex = 3),
                IngredientEntity(id = 0, recipeId = 0, refId = 5, name = "Salt", amount = 0.5, unit = "tsp", selectedUnit = "tsp", note = "", groupName = "For dough", orderIndex = 4),
                IngredientEntity(id = 0, recipeId = 0, refId = 6, name = "Sunflower oil", amount = 10.0, unit = "ml", selectedUnit = "ml", note = "", groupName = "For dough", orderIndex = 5),
                IngredientEntity(id = 0, recipeId = 0, refId = 7, name = "Butter", amount = 30.0, unit = "g", selectedUnit = "g", note = "melted", groupName = "For dough", orderIndex = 6),
                IngredientEntity(id = 0, recipeId = 0, refId = 8, name = "Wheat flour", amount = 400.0, unit = "g", selectedUnit = "g", note = "regular flour", groupName = "For dough", orderIndex = 7),
                IngredientEntity(id = 0, recipeId = 0, refId = 9, name = "Ground cinnamon", amount = 2.0, unit = "tsp", selectedUnit = "tsp", note = "", groupName = "For filling", orderIndex = 8),
                IngredientEntity(id = 0, recipeId = 0, refId = 10, name = "Butter", amount = 50.0, unit = "g", selectedUnit = "g", note = "softened", groupName = "For filling", orderIndex = 9),
                IngredientEntity(id = 0, recipeId = 0, refId = 11, name = "Sugar", amount = 3.0, unit = "tbsp", selectedUnit = "tbsp", note = "", groupName = "For filling", orderIndex = 10)
            )

            val steps = listOf(
                StepEntity(id = 0, recipeId = 0, stepNumber = 1, instructionText = "Mix @[#1], @[#2], @[#3], @[#4], @[#5], @[#6], melted @[#7] and @[#8] in a deep bowl. Knead into elastic dough, cover with a towel and let rise in a warm place until doubled (about 1-1.5 hours). #[1h15min]", imageUrisJson = "[]"),
                StepEntity(id = 0, recipeId = 0, stepNumber = 2, instructionText = "Roll out the risen dough into a thin rectangle. Mix soft @[#10] with @[#11] and @[#9], then spread evenly over one half of the rolled dough.", imageUrisJson = "[]"),
                StepEntity(id = 0, recipeId = 0, stepNumber = 3, instructionText = "Fold dough in half, covering the filled half with the plain half.", imageUrisJson = "[]"),
                StepEntity(id = 0, recipeId = 0, stepNumber = 4, instructionText = "Cut folded dough into thin strips about 1.5-2 cm wide, twist each strip into a rope, and shape into bun knots.", imageUrisJson = "[]"),
                StepEntity(id = 0, recipeId = 0, stepNumber = 5, instructionText = "Place on a parchment-lined baking sheet and bake in a preheated oven at 180°C for 15-20 minutes until golden brown. #[20min]", imageUrisJson = "[]")
            )

            val tags = listOf("Sample", "Tutorial", "Baking", "Buns", "Swedish")
            return SampleRecipePayload(recipe, ingredients, steps, tags)
        }

        val recipe = RecipeEntity(
            id = 0,
            title = "🥐 Шведские булочки с корицей (Образец)",
            prepTimeMinutes = 90,
            cookTimeMinutes = 20,
            servingsEnabled = true,
            baseServings = 12.0,
            yieldUnit = "штук",
            status = RecipeEntity.STATUS_VERIFIED,
            rating = 5,
            postCookNote = "лучше лепить большими и не переживать в духовке",
            chefHeatingType = "Духовка (режим верх-низ)",
            chefTemperature = "180 °C",
            chefTiming = "15-20 мин",
            chefReadinessSign = "Красивая румяная корочка",
            notes = "Для идеального результата все ингредиенты для теста должны быть теплыми (около 36-38 °C), чтобы активировать дрожжи. Для начинки используйте именно мягкое сливочное масло комнатной температуры, а не растопленное, чтобы оно не вытекало при формовке.",
            rawNotes = "",
            sourceUrl = "",
            imageUrisJson = "[]",
            calories = 240.0,
            protein = 4.0,
            fat = 8.0,
            carbs = 38.0,
            updatedAt = System.currentTimeMillis()
        )

        val ingredients = listOf(
            IngredientEntity(id = 0, recipeId = 0, refId = 1, name = "Молоко теплое", amount = 100.0, unit = "мл", selectedUnit = "г", note = "", groupName = "Для теста", orderIndex = 0),
            IngredientEntity(id = 0, recipeId = 0, refId = 2, name = "Вода", amount = 140.0, unit = "мл", selectedUnit = "мл", note = "теплая", groupName = "Для теста", orderIndex = 1),
            IngredientEntity(id = 0, recipeId = 0, refId = 3, name = "Дрожжи сухие", amount = 1.5, unit = "ч. л.", selectedUnit = "ч. л.", note = "", groupName = "Для теста", orderIndex = 2),
            IngredientEntity(id = 0, recipeId = 0, refId = 4, name = "Сахар", amount = 4.0, unit = "ч. л.", selectedUnit = "ч. л.", note = "", groupName = "Для теста", orderIndex = 3),
            IngredientEntity(id = 0, recipeId = 0, refId = 5, name = "Соль", amount = 0.5, unit = "ч. л.", selectedUnit = "ч. л.", note = "", groupName = "Для теста", orderIndex = 4),
            IngredientEntity(id = 0, recipeId = 0, refId = 6, name = "Подсолнечное масло", amount = 10.0, unit = "мл", selectedUnit = "мл", note = "", groupName = "Для теста", orderIndex = 5),
            IngredientEntity(id = 0, recipeId = 0, refId = 7, name = "Сливочное масло", amount = 30.0, unit = "г", selectedUnit = "г", note = "растопленное", groupName = "Для теста", orderIndex = 6),
            IngredientEntity(id = 0, recipeId = 0, refId = 8, name = "Мука пшеничная", amount = 400.0, unit = "г", selectedUnit = "г", note = "важно, самая обыкновенная мука, обработанная", groupName = "Для теста", orderIndex = 7),
            IngredientEntity(id = 0, recipeId = 0, refId = 9, name = "Корица молотая", amount = 2.0, unit = "ч. л.", selectedUnit = "ч. л.", note = "", groupName = "Для начинки", orderIndex = 8),
            IngredientEntity(id = 0, recipeId = 0, refId = 10, name = "Сливочное масло", amount = 50.0, unit = "г", selectedUnit = "г", note = "размягченное", groupName = "Для начинки", orderIndex = 9),
            IngredientEntity(id = 0, recipeId = 0, refId = 11, name = "Сахар", amount = 3.0, unit = "ст. л.", selectedUnit = "ст. л.", note = "", groupName = "Для начинки", orderIndex = 10)
        )

        val steps = listOf(
            StepEntity(id = 0, recipeId = 0, stepNumber = 1, instructionText = "Смешать в глубокой миске @[#1], @[#2], @[#3], @[#4], @[#5], @[#6], растопленное @[#7] и @[#8]. Замесить эластичное тесто, накрыть полотенцем и дать подняться в теплом месте вдвое (около 1-1.5 часов). #[1h15min]", imageUrisJson = "[]"),
            StepEntity(id = 0, recipeId = 0, stepNumber = 2, instructionText = "Раскатать подошедшее тесто в тонкий прямоугольник. Смешать мягкое @[#10] с @[#11] и @[#9], затем равномерно смазать этой смесью одну половину раскатанного пласта.", imageUrisJson = "[]"),
            StepEntity(id = 0, recipeId = 0, stepNumber = 3, instructionText = "Сложить тесто вдвое, накрыв несмазанной половиной половину с начинкой.", imageUrisJson = "[]"),
            StepEntity(id = 0, recipeId = 0, stepNumber = 4, instructionText = "Нарезать сложенное тесто на тонкие полоски шириной около 1.5-2 см, скрутить каждую полоску жгутиком и сформировать красивые булочки-узлы.", imageUrisJson = "[]"),
            StepEntity(id = 0, recipeId = 0, stepNumber = 5, instructionText = "Выложить заготовки на противень, застеленный пергаментом, и выпекать в разогретой духовке при температуре 180 °C в течение 15-20 минут до аппетитного румянца. #[20min]", imageUrisJson = "[]")
        )

        val tags = listOf("Образец", "Обучение", "Выпечка", "Булочки", "К чаю", "Шведская кухня")

        return SampleRecipePayload(recipe, ingredients, steps, tags)
    }
}

data class SampleRecipePayload(
    val recipe: RecipeEntity,
    val ingredients: List<IngredientEntity>,
    val steps: List<StepEntity>,
    val tags: List<String>
)
