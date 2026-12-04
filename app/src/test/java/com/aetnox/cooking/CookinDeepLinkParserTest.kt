package com.aetnox.cooking

import com.aetnox.cooking.domain.exporter.RecipeExporter
import com.aetnox.cooking.domain.util.CookinDeepLink
import com.aetnox.cooking.domain.util.CookinDeepLinkParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CookinDeepLinkParserTest {

    @Test
    fun `parses https and custom scheme recipe links`() {
        assertEquals(
            CookinDeepLink.CloudRecipe("ABCD234567"),
            CookinDeepLinkParser.parse("https://cooking.aetnox.workers.dev/r/ABCD234567")
        )
        assertEquals(
            CookinDeepLink.CloudRecipe("ABCD234567"),
            CookinDeepLinkParser.parse("https://cookin.app/r/ABCD234567")
        )
        assertEquals(
            CookinDeepLink.CloudRecipe("cloud-uuid-123"),
            CookinDeepLinkParser.parse("cookin://r/cloud-uuid-123")
        )
        assertEquals(
            CookinDeepLink.CloudRecipe("xyz-999"),
            CookinDeepLinkParser.parse("Попробуй рецепт: https://cooking.aetnox.workers.dev/recipe/xyz-999!")
        )
    }

    @Test
    fun `parses collection and author links`() {
        assertEquals(
            CookinDeepLink.CloudCollection(idOrCode = "CODE1234", accessCode = "CODE1234"),
            CookinDeepLinkParser.parse("https://cookin.app/c/CODE1234")
        )
        assertEquals(
            CookinDeepLink.CloudCollection(idOrCode = "desserts", accessCode = "SEC99"),
            CookinDeepLinkParser.parse("https://cookin.app/u/aetnox/c/desserts?code=SEC99")
        )
        assertEquals(
            CookinDeepLink.AuthorProfile("aetnox"),
            CookinDeepLinkParser.parse("https://cookin.app/u/aetnox")
        )
        assertNull(CookinDeepLinkParser.parse("https://example.com/r/123"))
    }

    @Test
    fun `importSingleRecipeFromJson preserves description, sequential refIds and string amount`() {
        val json = """
            {
              "title": "Apple Pie",
              "description": "Warm homemade pie",
              "ingredients": [
                { "name": "Flour", "amount": "160", "unit": "g", "groupName": "Dough", "note": "sifted" },
                { "name": "Sugar", "amount": 150, "unit": "g" }
              ],
              "steps": [
                "Mix @[#1] and @[#2]"
              ]
            }
        """.trimIndent()

        val parsed = RecipeExporter.importSingleRecipeFromJson(json)
        assertEquals("Warm homemade pie", parsed.recipe.description)
        assertEquals(2, parsed.ingredients.size)
        assertEquals(1, parsed.ingredients[0].refId)
        assertEquals(2, parsed.ingredients[1].refId)
        assertEquals(160.0, parsed.ingredients[0].amount, 0.001)
        assertTrue(parsed.ingredients[0].note == "sifted")
    }
}
