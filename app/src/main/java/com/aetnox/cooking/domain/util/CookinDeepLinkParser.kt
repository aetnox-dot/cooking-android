package com.aetnox.cooking.domain.util

import java.net.URI
import java.net.URLDecoder

sealed class CookinDeepLink {
    data class CloudRecipe(val idOrCode: String) : CookinDeepLink()
    data class CloudCollection(val idOrCode: String, val accessCode: String? = null) : CookinDeepLink()
    data class AuthorProfile(val slug: String) : CookinDeepLink()
}

/**
 * Парсер и генератор прямых ссылок Cookin' (https://cookin.app/... и cookin://...).
 * Не зависит от Android SDK, чтобы легко тестироваться в JVM unit-тестах.
 */
object CookinDeepLinkParser {
    private const val WEB_HOST = "cooking.aetnox.workers.dev"
    private val SUPPORTED_WEB_HOSTS = setOf("cooking.aetnox.workers.dev", "cookin.app")
    private val URL_EXTRACT_REGEX = Regex("""(?:https?://(?:www\.)?(?:cooking\.aetnox\.workers\.dev|cookin\.app)|cookin://)[^\s<>"']+""", RegexOption.IGNORE_CASE)

    fun buildRecipeShareUrl(idOrCode: String): String =
        "https://$WEB_HOST/r/${idOrCode.trim()}"

    fun buildRecipeQrUrl(idOrCode: String): String =
        buildRecipeShareUrl(idOrCode)

    fun buildCollectionShareUrl(codeOrId: String): String =
        "https://$WEB_HOST/c/${codeOrId.trim()}"

    fun buildCollectionQrUrl(codeOrId: String): String =
        buildCollectionShareUrl(codeOrId)

    fun buildAuthorShareUrl(slug: String): String =
        "https://$WEB_HOST/u/${slug.trim()}"

    fun extractFirstUrl(text: String?): String? {
        if (text.isNullOrBlank()) return null
        return URL_EXTRACT_REGEX.find(text)?.value?.trimEnd('.', ',', ';', '!', ')', ']')
    }

    fun parse(rawInput: String?): CookinDeepLink? {
        if (rawInput.isNullOrBlank()) return null
        val candidate = extractFirstUrl(rawInput) ?: rawInput.trim()
        val uri = runCatching { URI(candidate) }.getOrNull() ?: return null

        val scheme = uri.scheme?.lowercase() ?: return null
        val host = uri.host?.lowercase()?.removePrefix("www.")

        val segments: List<String> = when (scheme) {
            "http", "https" -> {
                if (host !in SUPPORTED_WEB_HOSTS) return null
                (uri.rawPath ?: "").split('/').filter { it.isNotBlank() }
            }
            "cookin" -> {
                val pathParts = (uri.rawPath ?: "").split('/').filter { it.isNotBlank() }
                if (!host.isNullOrBlank()) listOf(host) + pathParts else pathParts
            }
            else -> return null
        }.map { decodePart(it) }

        if (segments.isEmpty()) return null

        val queryParams = parseQuery(uri.rawQuery)

        return when (segments[0].lowercase()) {
            "r", "recipe", "recipes" -> {
                val id = segments.getOrNull(1)?.takeIf { it.isNotBlank() } ?: return null
                CookinDeepLink.CloudRecipe(id)
            }
            "c", "collection", "collections" -> {
                val id = segments.getOrNull(1)?.takeIf { it.isNotBlank() } ?: return null
                val code = queryParams["code"]?.takeIf { it.isNotBlank() }
                    ?: id.takeIf { looksLikeAccessCode(it) }
                CookinDeepLink.CloudCollection(idOrCode = id, accessCode = code)
            }
            "u", "user", "author" -> {
                val slug = segments.getOrNull(1)?.takeIf { it.isNotBlank() } ?: return null
                if (segments.getOrNull(2)?.lowercase() == "c" && !segments.getOrNull(3).isNullOrBlank()) {
                    val colSlug = segments[3]
                    val code = queryParams["code"]?.takeIf { it.isNotBlank() }
                    CookinDeepLink.CloudCollection(idOrCode = colSlug, accessCode = code)
                } else {
                    CookinDeepLink.AuthorProfile(slug)
                }
            }
            else -> null
        }
    }

    fun looksLikeAccessCode(value: String): Boolean {
        val clean = value.trim()
        return clean.length in 6..16 &&
            !clean.startsWith("cloud-", ignoreCase = true) &&
            !clean.startsWith("rcp_", ignoreCase = true) &&
            !clean.startsWith("col_", ignoreCase = true)
    }

    private fun decodePart(part: String): String =
        runCatching { URLDecoder.decode(part, "UTF-8") }.getOrDefault(part)

    private fun parseQuery(rawQuery: String?): Map<String, String> {
        if (rawQuery.isNullOrBlank()) return emptyMap()
        return rawQuery.split('&')
            .mapNotNull { pair ->
                val idx = pair.indexOf('=')
                if (idx <= 0) null
                else decodePart(pair.substring(0, idx)) to decodePart(pair.substring(idx + 1))
            }
            .toMap()
    }
}
