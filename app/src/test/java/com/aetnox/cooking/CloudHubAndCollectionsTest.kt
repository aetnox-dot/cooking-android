package com.aetnox.cooking

import com.aetnox.cooking.data.entity.RecipeEntity
import com.aetnox.cooking.data.remote.model.AuthorCatalogItemDto
import com.aetnox.cooking.data.remote.model.AuthorsResponse
import com.aetnox.cooking.data.remote.model.CloudRecipeResponse
import com.aetnox.cooking.data.remote.model.PublicCollectionItemDto
import com.aetnox.cooking.data.remote.model.PublicCollectionsResponse
import com.aetnox.cooking.data.remote.model.RateRecipeResponse
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudHubAndCollectionsTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Test
    fun testCloudRecipeResponseWithRatingAndSlug() {
        val rawJson = """
            {
                "recipe_id": "rcp_pasta_123",
                "title": "Паста Карбонара",
                "payload_json": "{}",
                "author_slug": "chef_mario",
                "my_rating": 5,
                "rating_avg": 4.8,
                "rating_count": 25,
                "access_code": "code123456"
            }
        """.trimIndent()

        val parsed = json.decodeFromString<CloudRecipeResponse>(rawJson)
        assertEquals("rcp_pasta_123", parsed.recipeId)
        assertEquals("Паста Карбонара", parsed.title)
        assertEquals("chef_mario", parsed.authorSlug)
        assertEquals(5, parsed.myRating)
        assertEquals(4.8, parsed.ratingAvg, 0.001)
        assertEquals(25, parsed.ratingCount)
        assertEquals("code123456", parsed.accessCode)
    }

    @Test
    fun testAuthorsResponseDeserialization() {
        val rawJson = """
            {
                "success": true,
                "page": 0,
                "has_more": false,
                "authors": [
                    {
                        "author_slug": "anna_baker",
                        "public_recipes_count": 12,
                        "public_collections_count": 3,
                        "avg_recipe_rating": 4.9,
                        "max_recipe_rating": 5.0,
                        "total_ratings_count": 40
                    }
                ]
            }
        """.trimIndent()

        val parsed = json.decodeFromString<AuthorsResponse>(rawJson)
        assertTrue(parsed.success)
        assertEquals(1, parsed.authors.size)
        val author = parsed.authors[0]
        assertEquals("anna_baker", author.authorSlug)
        assertEquals(12, author.publicRecipesCount)
        assertEquals(3, author.publicCollectionsCount)
        assertEquals(4.9, author.avgRecipeRating, 0.001)
    }

    @Test
    fun testPublicCollectionsResponseDeserialization() {
        val rawJson = """
            {
                "success": true,
                "page": 0,
                "has_more": false,
                "collections": [
                    {
                        "collection_id": "col_soups_1",
                        "title": "Зимние супы",
                        "description": "Согревающие рецепты",
                        "author_slug": "chef_alex",
                        "recipe_count": 5,
                        "slug": "winter-soups",
                        "access_code": "soup123456",
                        "updated_at": 1732000000000
                    }
                ]
            }
        """.trimIndent()

        val parsed = json.decodeFromString<PublicCollectionsResponse>(rawJson)
        assertTrue(parsed.success)
        assertEquals(1, parsed.collections.size)
        val item = parsed.collections[0]
        assertEquals("col_soups_1", item.collectionId)
        assertEquals("Зимние супы", item.title)
        assertEquals("chef_alex", item.authorSlug)
        assertEquals(5, item.recipeCount)
    }

    @Test
    fun testRateRecipeResponseDeserialization() {
        val ratedJson = """
            {
                "success": true,
                "rating_avg": 4.5,
                "rating_count": 10,
                "my_rating": 4
            }
        """.trimIndent()

        val rated = json.decodeFromString<RateRecipeResponse>(ratedJson)
        assertTrue(rated.success)
        assertEquals(4.5, rated.ratingAvg, 0.001)
        assertEquals(10, rated.ratingCount)
        assertEquals(4, rated.myRating)

        val unratedJson = """
            {
                "success": true,
                "rating_avg": 4.0,
                "rating_count": 9,
                "my_rating": null
            }
        """.trimIndent()

        val unrated = json.decodeFromString<RateRecipeResponse>(unratedJson)
        assertTrue(unrated.success)
        assertNull(unrated.myRating)
        assertEquals(9, unrated.ratingCount)
    }

    @Test
    fun testRecipeIdGenerationForCloudOrigin() {
        val rcpId1 = RecipeEntity.generateRecipeId("abc-123")
        assertEquals("rcp_abc-123", rcpId1)

        val rcpId2 = RecipeEntity.generateRecipeId("rcp_xyz-789")
        assertEquals("rcp_xyz-789", rcpId2)

        val rcpId3 = RecipeEntity.generateRecipeId(null)
        assertTrue(rcpId3.startsWith("rcp_"))
    }

    @Test
    fun testRecipeMetaIsPublicFlexibleBooleanAndInt() {
        val jsonWithBoolTrue = """
            {
                "recipe_id": "rcp_1",
                "title": "Суп",
                "is_public": true
            }
        """.trimIndent()
        val meta1 = json.decodeFromString<com.aetnox.cooking.data.remote.model.RecipeMeta>(jsonWithBoolTrue)
        assertTrue(meta1.isPublic)

        val jsonWithBoolFalse = """
            {
                "recipe_id": "rcp_2",
                "title": "Салат",
                "is_public": false
            }
        """.trimIndent()
        val meta2 = json.decodeFromString<com.aetnox.cooking.data.remote.model.RecipeMeta>(jsonWithBoolFalse)
        org.junit.Assert.assertFalse(meta2.isPublic)

        val jsonWithInt1 = """
            {
                "recipe_id": "rcp_3",
                "title": "Хлеб",
                "is_public": 1
            }
        """.trimIndent()
        val meta3 = json.decodeFromString<com.aetnox.cooking.data.remote.model.RecipeMeta>(jsonWithInt1)
        assertTrue(meta3.isPublic)

        val jsonWithInt0 = """
            {
                "recipe_id": "rcp_4",
                "title": "Чай",
                "is_public": 0
            }
        """.trimIndent()
        val meta4 = json.decodeFromString<com.aetnox.cooking.data.remote.model.RecipeMeta>(jsonWithInt0)
        org.junit.Assert.assertFalse(meta4.isPublic)
    }

    @Test
    fun testCollectionPartialUpdateSerialization() {
        val clientJson = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            explicitNulls = false
        }
        val req = com.aetnox.cooking.data.remote.model.CollectionSaveRequest(
            collectionId = "col_test_123",
            isPublic = false
        )
        val serialized = clientJson.encodeToString(req)
        assertTrue(serialized.contains("\"collection_id\":\"col_test_123\""))
        assertTrue(serialized.contains("\"is_public\":false"))
        org.junit.Assert.assertFalse(serialized.contains("\"title\""))
        org.junit.Assert.assertFalse(serialized.contains("\"recipes\""))
    }
}
