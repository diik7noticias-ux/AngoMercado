package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.StringReader
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import javax.xml.parsers.DocumentBuilderFactory

data class RealNewsArticle(
    val title: String,
    val summary: String,
    val sourceName: String,
    val sourceUrl: String,
    val publishedAt: Long,
)

object RealNewsFetcher {
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val localAngolaFeeds = listOf(
        "https://news.google.com/rss/search?q=Angola+OR+Luanda+infraestrutura+servi%C3%A7os&hl=pt-PT&gl=AO&ceid=AO:pt",
        "https://news.google.com/rss/search?q=Angola+sociedade+prov%C3%ADncias&hl=pt-PT&gl=AO&ceid=AO:pt",
    )

    private val economyAngolaFeeds = listOf(
        "https://news.google.com/rss/search?q=Angola+economia+BNA+kwanza+infla%C3%A7%C3%A3o&hl=pt-PT&gl=AO&ceid=AO:pt",
        "https://news.google.com/rss/search?q=Angola+mercados+neg%C3%B3cios+petr%C3%B3leo&hl=pt-PT&gl=AO&ceid=AO:pt",
    )

    private val globalAfricaFeeds = listOf(
        "https://news.google.com/rss/search?q=Africa+technology+economy+global&hl=en-US&gl=US&ceid=US:en",
        "https://news.google.com/rss/search?q=Angola+Africa+trade+innovation&hl=en-US&gl=US&ceid=US:en",
    )

    suspend fun fetchLiveAngolaNews(): List<RealNewsArticle> =
        fetchFeeds(localAngolaFeeds)

    suspend fun fetchNewsForAgent(
        agentId: String,
        topicFilter: String = "",
    ): List<RealNewsArticle> = withContext(Dispatchers.IO) {
        val baseFeeds = when (agentId) {
            "seed_teresa" -> localAngolaFeeds
            "seed_mateus" -> economyAngolaFeeds
            "seed_afonso" -> globalAfricaFeeds
            else -> localAngolaFeeds
        }

        val cleanFilter = topicFilter.trim()
        val targetedFeeds = if (cleanFilter.isNotBlank()) {
            if (agentId == "seed_afonso") {
                val encoded = URLEncoder.encode(cleanFilter, "UTF-8")
                listOf("https://news.google.com/rss/search?q=$encoded&hl=en-US&gl=US&ceid=US:en") + baseFeeds
            } else {
                val encoded = URLEncoder.encode("$cleanFilter Angola", "UTF-8")
                listOf("https://news.google.com/rss/search?q=$encoded&hl=pt-PT&gl=AO&ceid=AO:pt") + baseFeeds
            }
        } else {
            baseFeeds
        }

        fetchFeeds(targetedFeeds)
    }

    suspend fun fetchAllAgentNewsBuckets(): Map<String, List<RealNewsArticle>> = coroutineScope {
        val teresaDeferred = async { "seed_teresa" to fetchFeeds(localAngolaFeeds) }
        val mateusDeferred = async { "seed_mateus" to fetchFeeds(economyAngolaFeeds) }
        val afonsoDeferred = async { "seed_afonso" to fetchFeeds(globalAfricaFeeds) }
        listOf(teresaDeferred, mateusDeferred, afonsoDeferred)
            .awaitAll()
            .toMap()
            .filterValues { it.isNotEmpty() }
    }

    private suspend fun fetchFeeds(feeds: List<String>): List<RealNewsArticle> = withContext(Dispatchers.IO) {
        val articles = mutableListOf<RealNewsArticle>()
        for (feedUrl in feeds) {
            try {
                val req = Request.Builder()
                    .url(feedUrl)
                    .header("User-Agent", "KonexaoAngola/1.0 (Android News Reader)")
                    .get()
                    .build()

                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use
                    val xmlBody = resp.body?.string().orEmpty()
                    if (xmlBody.isBlank()) return@use
                    articles.addAll(parseRssXml(xmlBody))
                }
            } catch (_: Exception) {
                // Zero-hallucination: nunca inventar notícias se o RSS falhar
            }
        }
        articles.distinctBy { it.title.lowercase() }
    }

    private fun parseRssXml(xml: String): List<RealNewsArticle> {
        val list = mutableListOf<RealNewsArticle>()
        try {
            val factory = DocumentBuilderFactory.newInstance()
            val builder = factory.newDocumentBuilder()
            val doc = builder.parse(InputSource(StringReader(xml)))
            val items = doc.getElementsByTagName("item")

            for (i in 0 until items.length) {
                val node = items.item(i)
                if (node.nodeType == org.w3c.dom.Node.ELEMENT_NODE) {
                    val element = node as Element
                    val rawTitle = decodeEntities(element.getElementsByTagName("title").item(0)?.textContent.orEmpty().trim())
                    val link = element.getElementsByTagName("link").item(0)?.textContent.orEmpty().trim()
                    val description = element.getElementsByTagName("description").item(0)?.textContent.orEmpty().trim()
                    val pubDateStr = element.getElementsByTagName("pubDate").item(0)?.textContent.orEmpty().trim()
                    val xmlSource = decodeEntities(element.getElementsByTagName("source").item(0)?.textContent.orEmpty().trim())

                    if (rawTitle.isBlank()) continue

                    val inferredSource = if (rawTitle.contains(" - ")) {
                        rawTitle.substringAfterLast(" - ").trim()
                    } else {
                        ""
                    }
                    val sourceName = xmlSource.ifBlank { inferredSource }
                    if (sourceName.isBlank()) continue

                    val cleanTitle = if (rawTitle.contains(" - ")) {
                        rawTitle.substringBeforeLast(" - ").trim()
                    } else {
                        rawTitle
                    }
                    if (cleanTitle.isBlank()) continue

                    val cleanSummary = stripHtml(description)
                        .removeSuffix(sourceName)
                        .trim()
                        .take(220)

                    list.add(
                        RealNewsArticle(
                            title = cleanTitle,
                            summary = cleanSummary.ifBlank { cleanTitle },
                            sourceName = sourceName,
                            sourceUrl = link.ifBlank { "https://news.google.com" },
                            publishedAt = parseRssDate(pubDateStr),
                        ),
                    )
                }
            }
        } catch (_: Exception) {
            // XML parse error -> return whatever valid items were parsed (zero fabrication)
        }
        return list
    }

    private fun decodeEntities(raw: String): String {
        return raw
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun stripHtml(html: String): String {
        val noTags = html.replace(Regex("<[^>]*>"), " ")
        return decodeEntities(noTags)
    }

    private fun parseRssDate(dateStr: String): Long {
        if (dateStr.isBlank()) return System.currentTimeMillis()
        return try {
            val format = java.text.SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss Z", java.util.Locale.US)
            format.parse(dateStr)?.time ?: System.currentTimeMillis()
        } catch (_: Exception) {
            System.currentTimeMillis()
        }
    }
}
