package com.example.data.remote

import com.example.data.model.ConsoleSystem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.util.concurrent.TimeUnit

class WebRcadeParser(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {

    suspend fun fetchFeedFromUrl(url: String): Result<Pair<WebRcadeFeed, String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanUrl = url.trim()
                require(cleanUrl.startsWith("https://")) {
                    "Use uma URL segura iniciando com https://"
                }
                val request = Request.Builder()
                    .url(cleanUrl)
                    .header("Accept", "application/json, text/plain, */*")
                    .header("User-Agent", "ArkDeck-Android/1.0")
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        error("Erro HTTP ${response.code} ao baixar o feed JSON.")
                    }
                    val body = response.body?.string().orEmpty()
                    if (body.isBlank()) {
                        error("O arquivo JSON retornado está vazio.")
                    }
                    val feed = parseJson(rawJson = body, sourceUrl = cleanUrl)
                    feed to body
                }
            }
        }

    fun parseJson(rawJson: String, sourceUrl: String): WebRcadeFeed {
        val root = JSONObject(rawJson)
        val feedTitle = root.optString("longTitle").ifBlank {
            root.optString("title").ifBlank { "Feed WebRCade" }
        }
        val feedDescription = root.optString("description")
        val feedThumb = resolveUrl(root.optString("thumbnail"), sourceUrl)
        val feedBg = resolveUrl(root.optString("background"), sourceUrl)

        val categories = mutableListOf<WebRcadeCategory>()

        val categoriesArray = root.optJSONArray("categories")
        if (categoriesArray != null) {
            for (i in 0 until categoriesArray.length()) {
                val catObj = categoriesArray.optJSONObject(i) ?: continue
                val catTitle = catObj.optString("longTitle").ifBlank {
                    catObj.optString("title").ifBlank { "Geral" }
                }
                val catDesc = catObj.optString("description")
                val catThumb = resolveUrl(catObj.optString("thumbnail"), sourceUrl)
                val items = parseItemsArray(
                    array = catObj.optJSONArray("items"),
                    sourceUrl = sourceUrl,
                    categoryTitle = catTitle,
                    feedTitle = feedTitle,
                    fallbackThumb = catThumb
                )
                if (items.isNotEmpty()) {
                    categories.add(
                        WebRcadeCategory(
                            title = catTitle,
                            description = catDesc,
                            thumbnailUrl = catThumb,
                            items = items
                        )
                    )
                }
            }
        }

        // Also support flat root-level "items" feeds
        val rootItems = parseItemsArray(
            array = root.optJSONArray("items"),
            sourceUrl = sourceUrl,
            categoryTitle = "Destaques",
            feedTitle = feedTitle,
            fallbackThumb = feedThumb
        )
        if (rootItems.isNotEmpty()) {
            categories.add(
                0,
                WebRcadeCategory(
                    title = "Destaques",
                    description = feedDescription,
                    thumbnailUrl = feedThumb,
                    items = rootItems
                )
            )
        }

        val totalItems = categories.sumOf { it.items.size }
        if (totalItems == 0) {
            error("Nenhuma ROM com link (props.rom) foi encontrada neste JSON.")
        }

        return WebRcadeFeed(
            title = feedTitle,
            description = feedDescription,
            thumbnailUrl = feedThumb,
            backgroundUrl = feedBg,
            sourceUrl = sourceUrl,
            categories = categories,
            totalItems = totalItems
        )
    }

    private fun parseItemsArray(
        array: JSONArray?,
        sourceUrl: String,
        categoryTitle: String,
        feedTitle: String,
        fallbackThumb: String
    ): List<WebRcadeItem> {
        if (array == null) return emptyList()
        val list = mutableListOf<WebRcadeItem>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val props = obj.optJSONObject("props")
            val rawRomUrl = extractRomUrl(props, obj)
            val resolvedRomUrl = resolveUrl(rawRomUrl, sourceUrl)
            if (resolvedRomUrl.isBlank()) continue

            val title = obj.optString("title").ifBlank {
                obj.optString("longTitle").ifBlank {
                    resolvedRomUrl.substringAfterLast('/').substringBefore('?')
                }
            }
            val longTitle = obj.optString("longTitle").ifBlank { title }
            val description = obj.optString("description")
            val rawType = obj.optString("type")
            val detectedSystem = ConsoleSystem.fromWebRcadeType(rawType).let {
                if (it == ConsoleSystem.OTHER) ConsoleSystem.fromFileName(resolvedRomUrl) else it
            }
            val thumb = resolveUrl(obj.optString("thumbnail"), sourceUrl).ifBlank { fallbackThumb }
            val bg = resolveUrl(obj.optString("background"), sourceUrl)
            val key = "${detectedSystem.id}:${resolvedRomUrl.lowercase()}"

            list.add(
                WebRcadeItem(
                    uniqueKey = key,
                    title = title,
                    longTitle = longTitle,
                    description = description,
                    rawType = rawType.ifBlank { detectedSystem.id },
                    system = detectedSystem,
                    thumbnailUrl = thumb,
                    backgroundUrl = bg,
                    romUrl = resolvedRomUrl,
                    categoryTitle = categoryTitle,
                    feedTitle = feedTitle
                )
            )
        }
        return list
    }

    private fun extractRomUrl(props: JSONObject?, itemObj: JSONObject): String {
        if (props != null) {
            val romField = props.opt("rom")
            when (romField) {
                is String -> if (romField.isNotBlank()) return romField.trim()
                is JSONArray -> {
                    val first = romField.optString(0)
                    if (first.isNotBlank()) return first.trim()
                }
            }
            val mediaField = props.optString("media")
            if (mediaField.isNotBlank()) return mediaField.trim()
            val discField = props.optJSONArray("discs")?.optString(0).orEmpty()
            if (discField.isNotBlank()) return discField.trim()
        }
        return itemObj.optString("rom").trim()
    }

    private fun resolveUrl(candidate: String?, baseUrl: String): String {
        val raw = candidate?.trim().orEmpty()
        if (raw.isBlank()) return ""
        if (raw.startsWith("https://") || raw.startsWith("http://")) return raw
        if (!baseUrl.startsWith("http")) return raw
        return runCatching {
            URI(baseUrl).resolve(raw).toString()
        }.getOrDefault(raw)
    }

    companion object {
        const val SAMPLE_STRUCTURE_JSON = """{
  "title": "Meu Feed WebRCade",
  "longTitle": "Coleção Pessoal WebRCade",
  "categories": [
    {
      "title": "SNES",
      "items": [
        {
          "title": "Nome do Jogo",
          "type": "snes",
          "thumbnail": "https://exemplo.com/capa.png",
          "props": {
            "rom": "https://exemplo.com/jogo.sfc"
          }
        }
      ]
    }
  ]
}"""
    }
}
