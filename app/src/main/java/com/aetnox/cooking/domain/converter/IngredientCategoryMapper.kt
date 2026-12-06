package com.aetnox.cooking.domain.converter

import com.aetnox.cooking.ui.util.AppLocaleManager

object IngredientCategoryMapper {

    // Приоритетные составные/точные фразы для разрешения неоднозначностей
    // (например: «перец черный» -> специи, «перец болгарский» -> овощи; «масло оливковое» -> масла, «масло сливочное» -> молочка).
    private val explicitSpiceAndSaucePhrases = listOf(
        "перец черн", "черный перец", "перец красн", "красный перец", "перец чили",
        "перец душист", "перец горош", "молотый перец", "перец молот", "кайенск",
        "паприк", "black pepper", "white pepper", "chili", "chilli", "cayenne",
        "peppercorn", "ground pepper", "red pepper flakes",
        "масло растит", "растительное масло", "масло оливк", "оливковое масло",
        "масло подсолн", "подсолнечное масло", "масло кунжут", "масло льнян",
        "масло кокосов", "масло авокадо", "масло для жар", "масло кукурузн",
        "olive oil", "vegetable oil", "sunflower oil", "sesame oil", "coconut oil",
        "canola oil", "cooking oil", "avocado oil",
        "томатная паст", "томатный соус", "кетчуп", "соевый соус", "устричный соус",
        "рыбный соус", "терияки", "ворчестер", "песто", "горчиц", "хрен", "васаби",
        "майонез", "уксус", "бальзамик", "бальзамическ", "бульон", "соус",
        "tomato paste", "ketchup", "soy sauce", "oyster sauce", "fish sauce",
        "teriyaki", "worcestershire", "pesto", "mustard", "horseradish", "wasabi",
        "mayonnaise", "mayo", "vinegar", "balsamic", "broth", "stock", "sauce"
    )

    private val explicitDairyPhrases = listOf(
        "масло сливоч", "сливочное масло", "топлен", "гхи", "маргарин",
        "butter", "ghee", "margarine",
        "перепелиные яйц", "куриные яйц"
    )

    private val explicitPlantMilkOrPantryPhrases = listOf(
        "кокосовое молок", "миндальное молок", "соевое молок", "овсяное молок",
        "рисовое молок", "coconut milk", "almond milk", "soy milk", "oat milk"
    )

    private val explicitProducePhrases = listOf(
        "перец болгар", "болгарский перец", "сладкий перец", "перец сладк",
        "перец рамиро", "халапеньо", "bell pepper", "sweet pepper", "jalapeno"
    )

    private val seafoodKeywords = listOf(
        "рыб", "лосос", "семг", "форел", "горбуш", "кет", "нерк", "тунец", "тунц",
        "треск", "минта", "хек", "скумбри", "сельдь", "селедк", "судак", "окун",
        "карп", "дорадо", "сибас", "камбал", "палтус", "щук", "кревет", "лангуст",
        "миди", "кальмар", "осьминог", "гребеш", "икр", "устриц", "краб", "морепродукт",
        "fish", "salmon", "trout", "tuna", "cod", "mackerel", "herring", "pollock",
        "shrimp", "prawn", "mussel", "squid", "octopus", "scallop", "caviar", "crab",
        "oyster", "seafood", "anchov"
    )

    private val meatKeywords = listOf(
        "куриц", "курин", "индейк", "индюш", "говядин", "говяж", "свинин", "свин",
        "баранин", "баран", "телятин", "утк", "утин", "гус", "кролик", "фарш",
        "филе", "грудк", "бедр", "голен", "крылыш", "окороч", "вырезк", "антрекот",
        "стейк", "ребрыш", "ребра", "бекон", "грудинк", "ветчин", "колбас",
        "сосиск", "сардель", "сало", "печен", "сердеч", "желуд", "язык", "мяс",
        "хамон", "прошутт", "салями", "пастром",
        "chicken", "turkey", "beef", "pork", "lamb", "veal", "duck", "goose",
        "rabbit", "mince", "ground meat", "breast", "thigh", "wing", "drumstick",
        "steak", "rib", "bacon", "ham", "sausage", "salami", "prosciutto", "meat",
        "liver", "pastrami"
    )

    private val dairyKeywords = listOf(
        "молок", "сливк", "сливоч", "сыр", "моцарел", "пармезан", "сулугуни",
        "фет", "рикотт", "маскарпоне", "чеддер", "гауд", "бри", "камамбер",
        "дорблю", "брынз", "адыгейск", "творог", "творож", "сметан", "йогурт",
        "кефир", "ряженк", "простокваш", "айран", "мацони", "яйц", "яич",
        "желт", "белок", "белк", "сгущен",
        "milk", "cream", "cheese", "mozzarella", "parmesan", "feta", "ricotta",
        "mascarpone", "cheddar", "gouda", "brie", "cottage", "sour cream",
        "yogurt", "yoghurt", "kefir", "egg", "yolk", "condensed milk"
    )

    private val produceKeywords = listOf(
        "картоф", "картошк", "лук", "чеснок", "морков", "помидор", "томат",
        "черри", "огурец", "огурц", "зелен", "укроп", "петрушк", "базилик",
        "кинз", "мят", "шпинат", "руккол", "салат", "айсберг", "сельдере",
        "капуст", "брокколи", "кабач", "цукини", "баклажан", "тыкв", "свекл",
        "редис", "редьк", "реп", "горошек", "кукуруз", "спарж", "авокадо",
        "гриб", "шампиньон", "вешенк", "лисичк", "яблок", "груш", "банан",
        "апельсин", "мандарин", "лимон", "лайм", "грейпфрут", "персик", "абрикос",
        "слив", "нектарин", "виноград", "киви", "манго", "ананас", "гранат",
        "хурм", "инжир", "арбуз", "дын", "ягод", "клубник", "земляник", "малин",
        "вишн", "черешн", "голубик", "черник", "ежевик", "смородин", "клюкв",
        "брусник", "облепих", "крыжовник", "фрукт", "овощ",
        "potato", "onion", "garlic", "carrot", "tomato", "cucumber", "herb",
        "dill", "parsley", "basil", "cilantro", "mint", "spinach", "arugula",
        "lettuce", "celery", "cabbage", "broccoli", "cauliflower", "zucchini",
        "courgette", "eggplant", "aubergine", "pumpkin", "beet", "radish",
        "asparagus", "avocado", "mushroom", "apple", "pear", "banana", "orange",
        "tangerine", "lemon", "lime", "grapefruit", "peach", "apricot", "plum",
        "grape", "kiwi", "mango", "pineapple", "pomegranate", "watermelon",
        "melon", "berry", "berries", "strawberry", "raspberry", "cherry",
        "blueberry", "blackberry", "cranberry", "fruit", "vegetable"
    )

    private val bakeryKeywords = listOf(
        "хлеб", "батон", "булоч", "булк", "лаваш", "тортиль", "пита", "багет",
        "чиабатт", "круассан", "сухар", "панировоч", "лепешк", "тарталет",
        "корж", "тест", "слоен",
        "bread", "bun", "roll", "pita", "tortilla", "baguette", "ciabatta",
        "croissant", "breadcrumb", "pastry", "dough", "crust"
    )

    private val pantryKeywords = listOf(
        "мук", "рис", "греч", "макарон", "спагетти", "паст", "фетучини", "пенне",
        "лапш", "фунчоз", "удон", "овсян", "геркулес", "перлов", "пшен",
        "манк", "кускус", "булгур", "киноа", "чечевиц", "нут", "фасол", "горох",
        "сахар", "пудр", "крахмал", "сод", "дрожж", "разрыхлител", "желатин",
        "агар", "пектин", "хлопь", "мюсли", "гранол", "сухофрукт",
        "flour", "rice", "buckwheat", "pasta", "spaghetti", "noodle", "macaroni",
        "oat", "semolina", "couscous", "bulgur", "quinoa", "lentil", "chickpea",
        "bean", "pea", "sugar", "starch", "baking soda", "yeast", "baking powder",
        "gelatin", "agar", "cereal", "granola"
    )

    private val spicesKeywords = listOf(
        "соль", "специ", "приправ", "кориц", "ванилин", "ванил", "куркум",
        "карри", "зир", "кумин", "кориандр", "орегано", "тимьян", "розмарин",
        "шалфе", "гвоздик", "мускат", "кардамон", "имбир", "лавр", "перец",
        "масл", "шафран", "сумах", "майоран", "эстрагон", "тархун",
        "salt", "spice", "seasoning", "cinnamon", "vanilla", "turmeric", "curry",
        "cumin", "coriander", "paprika", "oregano", "thyme", "rosemary", "clove",
        "nutmeg", "cardamom", "ginger", "bay leaf", "pepper", "oil", "saffron"
    )

    private val sweetsKeywords = listOf(
        "шоколад", "какао", "орех", "миндал", "арахис", "фундук", "кешью",
        "фисташ", "пекан", "макадам", "кедров", "семеч", "кунжут", "мак",
        "кокос", "изюм", "кураг", "чернослив", "финик", "мед", "джем", "варень",
        "повидл", "сироп", "зефир", "мармелад", "пастил", "печень", "пряник",
        "вафл", "конфет", "чай", "кофе", "сок", "вод", "газиров", "компот",
        "морс", "лимонад", "вино", "пиво", "ром", "коньяк", "ликер", "матча",
        "chocolate", "cocoa", "nut", "almond", "peanut", "walnut", "hazelnut",
        "cashew", "pistachio", "seed", "sesame", "coconut", "raisin", "prune",
        "date", "honey", "jam", "syrup", "cookie", "biscuit", "candy", "tea",
        "coffee", "juice", "water", "soda", "wine", "beer", "rum", "matcha"
    )

    fun isOtherCategory(categoryName: String): Boolean {
        val norm = categoryName.trim()
        return norm.contains("Прочее", ignoreCase = true) || norm.contains("Other", ignoreCase = true)
    }

    fun isMeaningfulGroup(groupName: String): Boolean {
        val normGroup = groupName.trim()
        return normGroup.isNotBlank() &&
            !normGroup.equals("Общие продукты", ignoreCase = true) &&
            !normGroup.equals("General items", ignoreCase = true)
    }

    fun getCategoryForIngredient(
        ingredientName: String,
        originalGroupName: String = "",
        isEnglish: Boolean = AppLocaleManager.isEnglish
    ): String {
        if (isMeaningfulGroup(originalGroupName)) {
            return originalGroupName.trim()
        }

        val normalized = normalizeIngredientName(ingredientName)
        if (normalized.isBlank()) {
            return otherCategory(isEnglish)
        }
        val tokens = normalized.split(" ").filter { it.isNotBlank() }

        fun matches(keywords: List<String>): Boolean = keywords.any { kw ->
            if (kw.contains(" ")) {
                normalized.contains(kw)
            } else {
                tokens.any { token -> token.startsWith(kw) } || normalized.contains(kw)
            }
        }

        return when {
            explicitSpiceAndSaucePhrases.any { normalized.contains(it) } -> spicesCategory(isEnglish)
            explicitDairyPhrases.any { normalized.contains(it) } -> dairyCategory(isEnglish)
            explicitPlantMilkOrPantryPhrases.any { normalized.contains(it) } -> pantryCategory(isEnglish)
            explicitProducePhrases.any { normalized.contains(it) } -> produceCategory(isEnglish)

            matches(seafoodKeywords) -> seafoodCategory(isEnglish)
            matches(meatKeywords) -> meatCategory(isEnglish)
            matches(dairyKeywords) -> dairyCategory(isEnglish)
            matches(produceKeywords) -> produceCategory(isEnglish)
            matches(bakeryKeywords) -> bakeryCategory(isEnglish)
            matches(pantryKeywords) -> pantryCategory(isEnglish)
            matches(spicesKeywords) -> spicesCategory(isEnglish)
            matches(sweetsKeywords) -> sweetsCategory(isEnglish)
            else -> otherCategory(isEnglish)
        }
    }

    private fun normalizeIngredientName(raw: String): String {
        return raw.lowercase()
            .replace('ё', 'е')
            .replace(Regex("[^\\p{L}\\p{N}\\s-]"), " ")
            .replace("-", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun produceCategory(isEnglish: Boolean) =
        if (isEnglish) "🥬 Produce, Fruit & Berries" else "🥬 Овощи, фрукты и ягоды"

    private fun dairyCategory(isEnglish: Boolean) =
        if (isEnglish) "🥛 Dairy & Eggs" else "🥛 Молочные продукты и яйца"

    private fun meatCategory(isEnglish: Boolean) =
        if (isEnglish) "🥩 Meat & Poultry" else "🥩 Мясо и птица"

    private fun seafoodCategory(isEnglish: Boolean) =
        if (isEnglish) "🐟 Seafood & Fish" else "🐟 Рыба и морепродукты"

    private fun bakeryCategory(isEnglish: Boolean) =
        if (isEnglish) "🍞 Bakery & Bread" else "🍞 Хлеб и выпечка"

    private fun pantryCategory(isEnglish: Boolean) =
        if (isEnglish) "🌾 Grains & Pantry" else "🌾 Бакалея и крупы"

    private fun spicesCategory(isEnglish: Boolean) =
        if (isEnglish) "🧂 Spices, Sauces & Oils" else "🧂 Специи, соусы и масла"

    private fun sweetsCategory(isEnglish: Boolean) =
        if (isEnglish) "🍫 Snacks, Nuts & Drinks" else "🍫 Сладости, орехи и напитки"

    private fun otherCategory(isEnglish: Boolean) =
        if (isEnglish) "🛍️ Other" else "🛍️ Прочее"
}
