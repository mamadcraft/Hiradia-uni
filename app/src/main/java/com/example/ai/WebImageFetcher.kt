package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

private const val TAG = "WebImageFetcher"
private const val USER_AGENT = "HIRADIA-Academic-PDF/1.2 (Android; scientific-education)"

data class WebImageCandidate(
    val title: String,
    val imageUrl: String,
    val thumbUrl: String,
    val mimeType: String,
    val width: Int,
    val height: Int,
    val attribution: String,
    val pageUrl: String
)

data class DownloadedWebImage(
    val localPath: String,
    val title: String,
    val attribution: String,
    val sourceUrl: String
)

/**
 * Searches and downloads real, open-license scientific/educational photographs and diagrams
 * over HTTPS from Wikimedia Commons and Wikipedia REST APIs (media-list + summary),
 * with query expansion, scientific relevance ranking, usability verification, and optional border auto-trim.
 */
class WebImageFetcher(private val context: Context) {

    private val imageTools by lazy { ImageToolProcessor(context) }

    private fun imageDir(projectId: String? = null): File {
        val dir = if (!projectId.isNullOrBlank()) {
            File(context.filesDir, "projects/$projectId/images")
        } else {
            File(context.filesDir, "images")
        }
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    suspend fun searchScientificImages(
        query: String,
        limit: Int = 8,
        preferPersianWiki: Boolean = false
    ): List<WebImageCandidate> = withContext(Dispatchers.IO) {
        val cleanQuery = sanitizeSearchQuery(query)
        if (cleanQuery.isBlank()) return@withContext emptyList()

        val candidates = mutableListOf<WebImageCandidate>()
        fun addUnique(items: List<WebImageCandidate>) {
            items.forEach { cand ->
                val urlKey = cand.thumbUrl.ifBlank { cand.imageUrl }
                if (candidates.none { (it.thumbUrl.ifBlank { it.imageUrl }) == urlKey }) {
                    candidates += cand
                }
            }
        }

        // 1. Wikimedia Commons generator search with imageinfo & attribution metadata
        runCatching {
            addUnique(queryWikimediaCommons(cleanQuery, (limit * 2).coerceIn(8, 14)))
        }.onFailure { err ->
            Log.w(TAG, "Wikimedia Commons query failed for '$cleanQuery': ${err.message}")
        }

        // 2. Wikipedia article media-list & lead summary images (multi-figure article extraction)
        runCatching {
            val wikiMedia = fetchWikipediaMediaList(cleanQuery, limit = 4, preferPersian = preferPersianWiki)
            addUnique(wikiMedia)
        }.onFailure { err ->
            Log.w(TAG, "Wikipedia media-list failed for '$cleanQuery': ${err.message}")
        }

        // 3. Query expansion with scientific diagram keyword if high-res pool is thin
        if (candidates.size < limit && !cleanQuery.contains("diagram", ignoreCase = true)) {
            runCatching {
                addUnique(queryWikimediaCommons("$cleanQuery diagram", 6))
            }
        }

        candidates
            .sortedByDescending { scoreCandidate(it, cleanQuery) }
            .take(limit)
    }

    private fun queryWikimediaCommons(searchPhrase: String, gsrLimit: Int): List<WebImageCandidate> {
        val encoded = URLEncoder.encode(searchPhrase, "UTF-8")
        val apiUrl = "https://commons.wikimedia.org/w/api.php" +
            "?action=query" +
            "&generator=search" +
            "&gsrnamespace=6" +
            "&gsrlimit=$gsrLimit" +
            "&gsrsearch=$encoded" +
            "&prop=imageinfo" +
            "&iiprop=url|mime|size|extmetadata" +
            "&iiurlwidth=1200" +
            "&format=json"
        val json = fetchGetText(apiUrl)
        return parseWikimediaSearchJson(json, gsrLimit)
    }

    fun fetchWikipediaMediaList(
        topicOrQuery: String,
        limit: Int = 4,
        preferPersian: Boolean = false
    ): List<WebImageCandidate> {
        val clean = sanitizeSearchQuery(topicOrQuery)
        if (clean.isBlank()) return emptyList()
        val langs = if (preferPersian) listOf("en", "fa") else listOf("en")
        val out = mutableListOf<WebImageCandidate>()

        for (lang in langs) {
            val searchEncoded = URLEncoder.encode(clean, "UTF-8")
            val searchUrl = "https://$lang.wikipedia.org/w/api.php?action=opensearch&search=$searchEncoded&limit=3&namespace=0&format=json"
            val openSearchRaw = runCatching { fetchGetText(searchUrl) }.getOrNull() ?: continue
            val titlesArr = runCatching { JSONArray(openSearchRaw).optJSONArray(1) }.getOrNull() ?: continue
            for (i in 0 until titlesArr.length()) {
                val pageTitle = titlesArr.optString(i).trim()
                if (pageTitle.isBlank()) continue
                val slug = URLEncoder.encode(pageTitle.replace(' ', '_'), "UTF-8")

                // Lead summary image
                runCatching {
                    val sumJson = fetchGetText("https://$lang.wikipedia.org/api/rest_v1/page/summary/$slug")
                    parseWikipediaSummaryJson(sumJson)?.let { cand ->
                        if (out.none { it.thumbUrl == cand.thumbUrl }) out += cand
                    }
                }

                // Media list from article body
                runCatching {
                    val mediaJson = fetchGetText("https://$lang.wikipedia.org/api/rest_v1/page/media-list/$slug")
                    parseWikipediaMediaListJson(mediaJson, pageTitle, lang, limit).forEach { cand ->
                        if (out.none { it.thumbUrl == cand.thumbUrl }) out += cand
                    }
                }
                if (out.size >= limit) break
            }
            if (out.size >= limit) break
        }
        return out.take(limit)
    }

    suspend fun searchAndDownloadFirst(
        query: String,
        projectId: String? = null,
        trimBorders: Boolean = true
    ): DownloadedWebImage? = withContext(Dispatchers.IO) {
        val list = searchScientificImages(query, limit = 6)
        for (candidate in list) {
            val downloaded = downloadCandidate(candidate, projectId, trimBorders = trimBorders)
            if (downloaded != null) return@withContext downloaded
        }
        null
    }

    suspend fun downloadImageFromUrl(
        url: String,
        title: String,
        attribution: String,
        sourceUrl: String = url,
        projectId: String? = null,
        trimBorders: Boolean = true
    ): DownloadedWebImage? = downloadCandidate(
        candidate = WebImageCandidate(
            title = title,
            imageUrl = url,
            thumbUrl = url,
            mimeType = "image/jpeg",
            width = 600,
            height = 400,
            attribution = attribution,
            pageUrl = sourceUrl
        ),
        projectId = projectId,
        trimBorders = trimBorders
    )

    suspend fun downloadCandidate(
        candidate: WebImageCandidate,
        projectId: String? = null,
        trimBorders: Boolean = false
    ): DownloadedWebImage? = withContext(Dispatchers.IO) {
        val targetUrl = candidate.thumbUrl.ifBlank { candidate.imageUrl }
        if (!targetUrl.startsWith("https://")) return@withContext null

        val bytes = runCatching { fetchGetBytes(targetUrl) }.getOrNull() ?: return@withContext null
        if (bytes.size < 2_048) return@withContext null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth < 220 || bounds.outHeight < 160) return@withContext null

        var sample = 1
        while ((bounds.outWidth / (sample * 2)) >= 1280 && (bounds.outHeight / (sample * 2)) >= 1280) {
            sample *= 2
        }
        val decoded = BitmapFactory.decodeByteArray(
            bytes,
            0,
            bytes.size,
            BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
        ) ?: return@withContext null

        val outFile = File(imageDir(projectId), "web_${UUID.randomUUID().toString().take(8)}.jpg")
        try {
            FileOutputStream(outFile).use { fos ->
                decoded.compress(Bitmap.CompressFormat.JPEG, 88, fos)
            }
        } finally {
            decoded.recycle()
        }

        if (!imageTools.isUsableImageFile(outFile.absolutePath)) {
            outFile.delete()
            return@withContext null
        }

        val finalPath = if (trimBorders) {
            imageTools.autoTrimMargins(outFile.absolutePath, projectId) ?: outFile.absolutePath
        } else {
            outFile.absolutePath
        }

        DownloadedWebImage(
            localPath = finalPath,
            title = candidate.title,
            attribution = candidate.attribution.ifBlank { "Wikimedia Commons" },
            sourceUrl = candidate.pageUrl.ifBlank { targetUrl }
        )
    }

    private fun fetchGetText(urlStr: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 20_000
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) error("HTTP $code")
            return BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun fetchGetBytes(urlStr: String): ByteArray {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 24_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "image/jpeg,image/png,image/webp,*/*")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) error("HTTP $code")
            return conn.inputStream.use { it.readBytes() }
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        private val excludedTitleKeywords = listOf(
            "flag of", "coat of arms", "commons-logo", "ambox", "edit-clear", "wikibooks",
            "wikimedia", "symbol ", "icon ", "crystal clear", "nuvola"
        )
        private val scientificBoostKeywords = listOf(
            "diagram", "structure", "anatomy", "pathway", "cycle", "cell", "membrane",
            "reaction", "spectrum", "micrograph", "histology", "cross section", "scheme"
        )

        fun sanitizeSearchQuery(raw: String): String =
            raw.replace(Regex("[\\r\\n\\t]+"), " ")
                .replace(Regex("[^\\p{L}\\p{N}\\s\\-+]"), " ")
                .replace(Regex("\\s{2,}"), " ")
                .trim()
                .take(80)

        fun scoreCandidate(candidate: WebImageCandidate, query: String): Int {
            val lower = candidate.title.lowercase()
            if (excludedTitleKeywords.any { it in lower }) return -10_000
            var score = (candidate.width * candidate.height) / 25_000
            score = score.coerceAtMost(120)
            if (candidate.width >= candidate.height) score += 25
            scientificBoostKeywords.forEach { kw ->
                if (kw in lower) score += 18
            }
            query.lowercase().split(' ').filter { it.length >= 3 }.forEach { token ->
                if (token in lower) score += 20
            }
            return score
        }

        fun parseWikimediaSearchJson(rawJson: String, limit: Int = 8): List<WebImageCandidate> {
            val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return emptyList()
            val pages = root.optJSONObject("query")?.optJSONObject("pages") ?: return emptyList()
            val out = mutableListOf<WebImageCandidate>()
            val keys = pages.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val pageObj = pages.optJSONObject(key) ?: continue
                val infoArr = pageObj.optJSONArray("imageinfo") ?: continue
                val info = infoArr.optJSONObject(0) ?: continue
                val mime = info.optString("mime").lowercase()
                if (mime !in setOf("image/jpeg", "image/jpg", "image/png", "image/webp")) continue

                val width = info.optInt("width", 0)
                val height = info.optInt("height", 0)
                val thumbUrl = info.optString("thumburl")
                val origUrl = info.optString("url")
                val usableUrl = thumbUrl.ifBlank { origUrl }
                if (!usableUrl.startsWith("https://")) continue
                if (width in 1 until 260 || height in 1 until 180) continue

                val cleanTitle = pageObj.optString("title")
                    .removePrefix("File:")
                    .substringBeforeLast('.')
                    .replace('_', ' ')
                    .trim()
                if (excludedTitleKeywords.any { it in cleanTitle.lowercase() }) continue

                val extMeta = info.optJSONObject("extmetadata")
                val rawArtist = extMeta?.optJSONObject("Artist")?.optString("value").orEmpty()
                    .replace(Regex("<[^>]*>"), " ")
                    .replace(Regex("\\s{2,}"), " ")
                    .trim()
                    .take(60)
                val license = extMeta?.optJSONObject("LicenseShortName")?.optString("value").orEmpty().trim()
                val attribution = buildString {
                    append("Wikimedia Commons")
                    if (rawArtist.isNotBlank()) append(" • ").append(rawArtist)
                    if (license.isNotBlank()) append(" (").append(license).append(")")
                }

                out += WebImageCandidate(
                    title = cleanTitle.ifBlank { "Scientific Figure" },
                    imageUrl = origUrl,
                    thumbUrl = usableUrl,
                    mimeType = mime,
                    width = width,
                    height = height,
                    attribution = attribution,
                    pageUrl = info.optString("descriptionurl")
                )
            }
            return out.sortedByDescending { it.width * it.height }.take(limit)
        }

        fun parseWikipediaMediaListJson(
            rawJson: String,
            articleTitle: String,
            lang: String = "en",
            limit: Int = 4
        ): List<WebImageCandidate> {
            val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return emptyList()
            val items = root.optJSONArray("items") ?: return emptyList()
            val out = mutableListOf<WebImageCandidate>()
            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                if (item.optString("type") != "image") continue
                val titleRaw = item.optString("title").removePrefix("File:").substringBeforeLast('.').replace('_', ' ').trim()
                if (excludedTitleKeywords.any { it in titleRaw.lowercase() }) continue
                val captionText = item.optJSONObject("caption")?.optString("text").orEmpty().trim()
                val srcset = item.optJSONArray("srcset")
                var chosenSrc = ""
                if (srcset != null && srcset.length() > 0) {
                    val last = srcset.optJSONObject(srcset.length() - 1)?.optString("src").orEmpty()
                    val first = srcset.optJSONObject(0)?.optString("src").orEmpty()
                    chosenSrc = last.ifBlank { first }
                }
                if (chosenSrc.isBlank()) {
                    val orig = item.optJSONObject("original")
                    chosenSrc = orig?.optString("source").orEmpty()
                }
                if (chosenSrc.startsWith("//")) chosenSrc = "https:$chosenSrc"
                if (!chosenSrc.startsWith("https://")) continue
                val lower = chosenSrc.lowercase()
                if (lower.endsWith(".svg") || lower.endsWith(".gif")) continue

                val w = item.optJSONObject("original")?.optInt("width", 640) ?: 640
                val h = item.optJSONObject("original")?.optInt("height", 440) ?: 440
                if (w in 1 until 240 || h in 1 until 170) continue

                out += WebImageCandidate(
                    title = captionText.ifBlank { titleRaw }.ifBlank { articleTitle },
                    imageUrl = chosenSrc,
                    thumbUrl = chosenSrc,
                    mimeType = if (lower.endsWith(".png")) "image/png" else "image/jpeg",
                    width = w,
                    height = h,
                    attribution = "Wikipedia ($lang) • $articleTitle",
                    pageUrl = "https://$lang.wikipedia.org/wiki/${articleTitle.replace(' ', '_')}"
                )
                if (out.size >= limit) break
            }
            return out
        }

        fun parseWikipediaSummaryJson(rawJson: String): WebImageCandidate? {
            val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null
            val thumb = root.optJSONObject("thumbnail") ?: root.optJSONObject("originalimage") ?: return null
            val src = thumb.optString("source")
            if (!src.startsWith("https://")) return null
            val lower = src.lowercase()
            if (lower.endsWith(".svg") || lower.endsWith(".gif")) return null
            val width = thumb.optInt("width", 0)
            val height = thumb.optInt("height", 0)
            if (width in 1 until 240 || height in 1 until 180) return null
            val title = root.optString("title").trim().ifBlank { "Wikipedia Scientific Figure" }
            val pageUrl = root.optJSONObject("content_urls")?.optJSONObject("desktop")?.optString("page").orEmpty()
            return WebImageCandidate(
                title = title,
                imageUrl = root.optJSONObject("originalimage")?.optString("source").orEmpty().ifBlank { src },
                thumbUrl = src,
                mimeType = if (lower.endsWith(".png")) "image/png" else "image/jpeg",
                width = width,
                height = height,
                attribution = "Wikipedia • $title",
                pageUrl = pageUrl
            )
        }
    }
}
