package com.example.ai

import android.annotation.SuppressLint
import android.content.Context
import android.net.http.SslError
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.webkit.SslErrorHandler
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.resume

private const val TAG = "AgenticWebResearcher"

data class SectionResearchTarget(
    val sectionIndex: Int,
    val googleQuery: String = "",
    val wikipediaTopic: String = "",
    val directUrls: List<String> = emptyList()
)

data class ScrapedWebImage(
    val id: String,
    val url: String,
    val alt: String,
    val context: String,
    val width: Int,
    val height: Int,
    val sourceLabel: String
)

data class WebSnippetItem(
    val id: String,
    val category: String,
    val sourceLabel: String,
    val text: String
)

data class WebResearchDigest(
    val snippets: List<WebSnippetItem> = emptyList(),
    val images: List<ScrapedWebImage> = emptyList(),
    val sectionSnippetIds: Map<Int, List<String>> = emptyMap(),
    val sectionImageIds: Map<Int, List<String>> = emptyMap()
) {
    fun findImageById(id: String): ScrapedWebImage? {
        val clean = id.trim()
        if (clean.isBlank()) return null
        return images.firstOrNull { it.id.equals(clean, ignoreCase = true) }
    }

    fun buildCompactDigestForBatch(sectionIndices: List<Int>, maxSnippets: Int = 8, maxImages: Int = 8): String {
        val targetSet = sectionIndices.toSet()
        val chosenSnippetIds = targetSet.flatMap { sectionSnippetIds[it].orEmpty() }.distinct()
            .ifEmpty { snippets.map { it.id } }
            .take(maxSnippets)
        val chosenImageIds = targetSet.flatMap { sectionImageIds[it].orEmpty() }.distinct()
            .ifEmpty { images.map { it.id } }
            .take(maxImages)

        val chosenSnippets = chosenSnippetIds.mapNotNull { id -> snippets.firstOrNull { it.id == id } }
        val chosenImages = chosenImageIds.mapNotNull { id -> images.firstOrNull { it.id == id } }
        if (chosenSnippets.isEmpty() && chosenImages.isEmpty()) return ""

        return buildString {
            if (chosenSnippets.isNotEmpty()) {
                appendLine("VERIFIED WEB/SCHOLARLY FACTS (cite ID if used):")
                chosenSnippets.forEach { s ->
                    appendLine("- [${s.id}] (${s.category} • ${s.sourceLabel}): ${s.text.take(150)}")
                }
            }
            if (chosenImages.isNotEmpty()) {
                appendLine("VERIFIED WEB IMAGES (set visualAction='WEB_IMAGE' and selectedWebImageId to matching IMG id):")
                chosenImages.forEach { img ->
                    appendLine("- [${img.id}] ${img.alt.take(55)} | ${img.context.take(65)} | ${img.width}x${img.height} | ${img.sourceLabel}")
                }
            }
        }
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("snippets", JSONArray().apply {
            snippets.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("category", s.category)
                    put("sourceLabel", s.sourceLabel)
                    put("text", s.text)
                })
            }
        })
        put("images", JSONArray().apply {
            images.forEach { img ->
                put(JSONObject().apply {
                    put("id", img.id)
                    put("url", img.url)
                    put("alt", img.alt)
                    put("context", img.context)
                    put("width", img.width)
                    put("height", img.height)
                    put("sourceLabel", img.sourceLabel)
                })
            }
        })
        put("sectionSnippetIds", JSONObject().apply {
            sectionSnippetIds.forEach { (k, v) -> put(k.toString(), JSONArray(v)) }
        })
        put("sectionImageIds", JSONObject().apply {
            sectionImageIds.forEach { (k, v) -> put(k.toString(), JSONArray(v)) }
        })
    }

    companion object {
        fun fromJson(obj: JSONObject): WebResearchDigest {
            val sArr = obj.optJSONArray("snippets") ?: JSONArray()
            val snippets = (0 until sArr.length()).mapNotNull { i ->
                val it = sArr.optJSONObject(i) ?: return@mapNotNull null
                WebSnippetItem(
                    id = it.optString("id"),
                    category = it.optString("category"),
                    sourceLabel = it.optString("sourceLabel"),
                    text = it.optString("text")
                )
            }
            val iArr = obj.optJSONArray("images") ?: JSONArray()
            val images = (0 until iArr.length()).mapNotNull { i ->
                val it = iArr.optJSONObject(i) ?: return@mapNotNull null
                ScrapedWebImage(
                    id = it.optString("id"),
                    url = it.optString("url"),
                    alt = it.optString("alt"),
                    context = it.optString("context"),
                    width = it.optInt("width", 480),
                    height = it.optInt("height", 320),
                    sourceLabel = it.optString("sourceLabel")
                )
            }
            fun parseIdMap(mapObj: JSONObject?): Map<Int, List<String>> {
                if (mapObj == null) return emptyMap()
                val res = mutableMapOf<Int, List<String>>()
                val keys = mapObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val idx = k.toIntOrNull() ?: continue
                    val arr = mapObj.optJSONArray(k) ?: continue
                    res[idx] = (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
                }
                return res
            }
            return WebResearchDigest(
                snippets = snippets,
                images = images,
                sectionSnippetIds = parseIdMap(obj.optJSONObject("sectionSnippetIds")),
                sectionImageIds = parseIdMap(obj.optJSONObject("sectionImageIds"))
            )
        }
    }
}

private data class JsPageExtract(
    val url: String,
    val title: String,
    val text: String,
    val images: List<ScrapedWebImage>
)

/**
 * Executes AI-directed multi-source web research using:
 * 1) Wikipedia REST Summary & Media-List galleries,
 * 2) Wikimedia Commons scientific image search + expansion,
 * 3) OpenAlex peer-reviewed scholarly API abstracts/DOIs,
 * 4) Headless JS-capable WebView `<figure>` & `<img>` extraction.
 */
class AgenticWebResearcher(
    private val context: Context,
    private val webImageFetcher: WebImageFetcher
) {

    suspend fun executeResearchPlan(
        targets: List<SectionResearchTarget>,
        preferPersianWiki: Boolean = false
    ): WebResearchDigest = withContext(Dispatchers.IO) {
        if (targets.isEmpty()) return@withContext WebResearchDigest()

        val wCounter = AtomicInteger(0)
        val iCounter = AtomicInteger(0)
        val snippets = mutableListOf<WebSnippetItem>()
        val images = mutableListOf<ScrapedWebImage>()
        val secSnippets = mutableMapOf<Int, MutableList<String>>()
        val secImages = mutableMapOf<Int, MutableList<String>>()
        val lock = Any()
        val semaphore = Semaphore(2)

        coroutineScope {
            targets.take(6).map { target ->
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        val localSnippets = mutableListOf<WebSnippetItem>()
                        val localImages = mutableListOf<ScrapedWebImage>()

                        // 1. Wikipedia topic summary + lead image + media-list gallery
                        val wikiTopic = target.wikipediaTopic.trim().ifBlank { target.googleQuery.trim() }
                        if (wikiTopic.isNotBlank()) {
                            fetchWikipediaDigest(wikiTopic, preferPersianWiki)?.let { (sumText, leadImg) ->
                                if (sumText.isNotBlank()) {
                                    val wId = "W${wCounter.incrementAndGet()}"
                                    localSnippets += WebSnippetItem(
                                        id = wId,
                                        category = "Wikipedia",
                                        sourceLabel = wikiTopic.take(28),
                                        text = sumText.take(170)
                                    )
                                }
                                if (leadImg != null) {
                                    val iId = "IMG${iCounter.incrementAndGet()}"
                                    localImages += ScrapedWebImage(
                                        id = iId,
                                        url = leadImg.thumbUrl.ifBlank { leadImg.imageUrl },
                                        alt = leadImg.title,
                                        context = wikiTopic,
                                        width = leadImg.width.coerceAtLeast(480),
                                        height = leadImg.height.coerceAtLeast(360),
                                        sourceLabel = leadImg.attribution
                                    )
                                }
                            }
                            runCatching {
                                webImageFetcher.fetchWikipediaMediaList(wikiTopic, limit = 2, preferPersian = preferPersianWiki)
                            }.getOrDefault(emptyList()).forEach { cand ->
                                val url = cand.thumbUrl.ifBlank { cand.imageUrl }
                                if (localImages.none { it.url == url }) {
                                    val iId = "IMG${iCounter.incrementAndGet()}"
                                    localImages += ScrapedWebImage(
                                        id = iId,
                                        url = url,
                                        alt = cand.title,
                                        context = wikiTopic,
                                        width = cand.width.coerceAtLeast(480),
                                        height = cand.height.coerceAtLeast(360),
                                        sourceLabel = cand.attribution
                                    )
                                }
                            }
                        }

                        // 2. OpenAlex peer-reviewed scholarly abstracts (no API key needed)
                        val scholarlyQuery = target.googleQuery.ifBlank { wikiTopic }.trim()
                        if (scholarlyQuery.isNotBlank()) {
                            runCatching { fetchOpenAlexScholarlySnippets(scholarlyQuery) }
                                .getOrDefault(emptyList())
                                .forEach { (sourceLbl, snippetTxt) ->
                                    val wId = "W${wCounter.incrementAndGet()}"
                                    localSnippets += WebSnippetItem(
                                        id = wId,
                                        category = "OpenAlex",
                                        sourceLabel = sourceLbl,
                                        text = snippetTxt
                                    )
                                }
                        }

                        // 3. Wikimedia Commons ranked scientific photos/diagrams
                        val imgQuery = target.googleQuery.ifBlank { target.wikipediaTopic }.trim()
                        if (imgQuery.isNotBlank()) {
                            runCatching {
                                webImageFetcher.searchScientificImages(
                                    query = imgQuery,
                                    limit = 3,
                                    preferPersianWiki = preferPersianWiki
                                )
                            }.getOrDefault(emptyList()).forEach { cand ->
                                val url = cand.thumbUrl.ifBlank { cand.imageUrl }
                                if (localImages.none { it.url == url }) {
                                    val iId = "IMG${iCounter.incrementAndGet()}"
                                    localImages += ScrapedWebImage(
                                        id = iId,
                                        url = url,
                                        alt = cand.title,
                                        context = imgQuery,
                                        width = cand.width.coerceAtLeast(480),
                                        height = cand.height.coerceAtLeast(360),
                                        sourceLabel = cand.attribution
                                    )
                                }
                            }
                        }

                        // 4. Headless JS WebView scraping of AI-directed URLs or Google search page
                        val candidateUrls = buildList {
                            target.directUrls
                                .map { it.trim() }
                                .filter { it.startsWith("https://") }
                                .take(2)
                                .forEach { add(it) }
                            if (isEmpty() && target.googleQuery.isNotBlank()) {
                                val enc = URLEncoder.encode(target.googleQuery.trim(), "UTF-8")
                                add("https://www.google.com/search?q=$enc&hl=en")
                            }
                        }.take(2)

                        for (url in candidateUrls) {
                            val jsExtract = loadUrlViaJsBrowser(url)
                            if (jsExtract != null) {
                                if (jsExtract.text.isNotBlank()) {
                                    val wId = "W${wCounter.incrementAndGet()}"
                                    val cleanExcerpt = jsExtract.text
                                        .replace(Regex("\\s+"), " ")
                                        .trim()
                                        .take(165)
                                    val host = runCatching { URL(url).host.removePrefix("www.") }.getOrDefault("Web")
                                    localSnippets += WebSnippetItem(
                                        id = wId,
                                        category = if ("google." in host) "Google Web" else "Site",
                                        sourceLabel = host,
                                        text = cleanExcerpt
                                    )
                                }
                                jsExtract.images.take(2).forEach { img ->
                                    if (localImages.none { it.url == img.url }) {
                                        val iId = "IMG${iCounter.incrementAndGet()}"
                                        localImages += img.copy(id = iId)
                                    }
                                }
                            }
                        }

                        synchronized(lock) {
                            snippets += localSnippets
                            images += localImages
                            val sList = secSnippets.getOrPut(target.sectionIndex) { mutableListOf() }
                            localSnippets.forEach { sList += it.id }
                            val iList = secImages.getOrPut(target.sectionIndex) { mutableListOf() }
                            localImages.forEach { iList += it.id }
                        }
                    }
                }
            }.awaitAll()
        }

        WebResearchDigest(
            snippets = snippets,
            images = images,
            sectionSnippetIds = secSnippets,
            sectionImageIds = secImages
        )
    }

    private fun fetchOpenAlexScholarlySnippets(query: String): List<Pair<String, String>> {
        val clean = WebImageFetcher.sanitizeSearchQuery(query)
        if (clean.isBlank()) return emptyList()
        val enc = URLEncoder.encode(clean, "UTF-8")
        val url = "https://api.openalex.org/works?search=$enc&per-page=2&select=title,publication_year,doi,abstract_inverted_index"
        val raw = getText(url)
        val results = runCatching { JSONObject(raw).optJSONArray("results") }.getOrNull() ?: return emptyList()
        val out = mutableListOf<Pair<String, String>>()
        for (i in 0 until results.length()) {
            val item = results.optJSONObject(i) ?: continue
            val title = item.optString("title").trim()
            val year = item.optInt("publication_year", 0)
            val invIdx = item.optJSONObject("abstract_inverted_index")
            val abstractText = reconstructInvertedAbstract(invIdx)
            val combined = buildString {
                if (title.isNotBlank()) append(title)
                if (year > 0) append(" ($year)")
                if (abstractText.isNotBlank()) {
                    if (isNotEmpty()) append(": ")
                    append(abstractText)
                }
            }.take(165).trim()
            if (combined.length >= 25) {
                val doiLabel = item.optString("doi").removePrefix("https://doi.org/").take(26).ifBlank { "OpenAlex" }
                out += doiLabel to combined
            }
        }
        return out
    }

    private fun reconstructInvertedAbstract(invIdx: JSONObject?): String {
        if (invIdx == null) return ""
        val wordsByPos = sortedMapOf<Int, String>()
        val keys = invIdx.keys()
        while (keys.hasNext()) {
            val word = keys.next()
            val positions = invIdx.optJSONArray(word) ?: continue
            for (i in 0 until positions.length()) {
                val pos = positions.optInt(i, -1)
                if (pos in 0..45) wordsByPos[pos] = word
            }
        }
        return wordsByPos.values.joinToString(" ").trim()
    }

    private fun fetchWikipediaDigest(query: String, preferPersian: Boolean): Pair<String, WebImageCandidate?>? {
        val clean = WebImageFetcher.sanitizeSearchQuery(query)
        if (clean.isBlank()) return null
        val langs = if (preferPersian) listOf("en", "fa") else listOf("en")
        for (lang in langs) {
            val res = runCatching {
                val enc = URLEncoder.encode(clean, "UTF-8")
                val openRaw = getText("https://$lang.wikipedia.org/w/api.php?action=opensearch&search=$enc&limit=2&namespace=0&format=json")
                val titles = JSONArray(openRaw).optJSONArray(1) ?: return@runCatching null
                val firstTitle = (0 until titles.length()).firstNotNullOfOrNull {
                    titles.optString(it).trim().takeIf { t -> t.isNotBlank() }
                } ?: return@runCatching null
                val slug = URLEncoder.encode(firstTitle.replace(' ', '_'), "UTF-8")
                val sumRaw = getText("https://$lang.wikipedia.org/api/rest_v1/page/summary/$slug")
                val obj = JSONObject(sumRaw)
                val extract = obj.optString("extract").trim()
                val img = WebImageFetcher.parseWikipediaSummaryJson(sumRaw)
                extract to img
            }.getOrNull()
            if (res != null && (res.first.isNotBlank() || res.second != null)) return res
        }
        return null
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun loadUrlViaJsBrowser(targetUrl: String): JsPageExtract? {
        if (!targetUrl.startsWith("https://")) return null
        return withTimeoutOrNull(9_000L) {
            withContext(Dispatchers.Main) {
                var webView: WebView? = null
                try {
                    suspendCancellableCoroutine<JsPageExtract?> { cont ->
                        val wv = runCatching { WebView(context) }.getOrElse { err ->
                            Log.d(TAG, "WebView unavailable in environment (${err.message})")
                            cont.resume(null)
                            return@suspendCancellableCoroutine
                        }
                        webView = wv
                        wv.settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            loadsImagesAutomatically = true
                            allowFileAccess = false
                            allowContentAccess = false
                            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            userAgentString = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/124.0 Mobile Safari/537.36"
                        }

                        var finished = false
                        val handler = Handler(Looper.getMainLooper())
                        wv.webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                val nextUrl = request?.url?.toString().orEmpty()
                                return !nextUrl.startsWith("https://")
                            }

                            override fun onReceivedSslError(view: WebView?, handler: SslErrorHandler?, error: SslError?) {
                                handler?.cancel()
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                if (finished || !cont.isActive) return
                                finished = true
                                handler.postDelayed({
                                    if (!cont.isActive) return@postDelayed
                                    val js = """
                                        (function(){
                                          try {
                                            var txt = (document.body && document.body.innerText) ? document.body.innerText.replace(/\s+/g,' ').trim().slice(0, 1800) : '';
                                            var imgs = [];
                                            var figEls = document.querySelectorAll('figure img');
                                            var els = figEls.length ? Array.from(figEls).concat(Array.from(document.images || [])) : Array.from(document.images || []);
                                            var seen = {};
                                            for (var i = 0; i < els.length && imgs.length < 6; i++) {
                                              var im = els[i];
                                              var srcset = (im.getAttribute && im.getAttribute('srcset')) || '';
                                              var bestSrc = im.currentSrc || im.src || '';
                                              if (srcset) {
                                                var parts = srcset.split(',');
                                                var last = parts[parts.length - 1].trim().split(' ')[0];
                                                if (last && last.indexOf('https://') === 0) bestSrc = last;
                                              }
                                              if (bestSrc.indexOf('https://') === 0 && !seen[bestSrc] && (im.naturalWidth || 0) >= 260 && (im.naturalHeight || 0) >= 180) {
                                                seen[bestSrc] = true;
                                                var fig = im.closest ? im.closest('figure') : null;
                                                var capEl = fig ? fig.querySelector('figcaption') : null;
                                                var altText = (capEl && capEl.innerText) ? capEl.innerText.trim() : (im.alt || '');
                                                imgs.push({
                                                  url: bestSrc,
                                                  alt: altText.slice(0, 90),
                                                  w: im.naturalWidth || 0,
                                                  h: im.naturalHeight || 0
                                                });
                                              }
                                            }
                                            return JSON.stringify({ title: document.title || '', text: txt, images: imgs });
                                          } catch(e) { return '{}'; }
                                        })();
                                    """.trimIndent()
                                    wv.evaluateJavascript(js) { rawJson ->
                                        if (cont.isActive) {
                                            cont.resume(parseJsEvalResult(targetUrl, rawJson))
                                        }
                                    }
                                }, 650L)
                            }
                        }

                        cont.invokeOnCancellation {
                            handler.removeCallbacksAndMessages(null)
                            runCatching { wv.stopLoading(); wv.destroy() }
                        }
                        wv.loadUrl(targetUrl)
                    }
                } finally {
                    runCatching {
                        webView?.stopLoading()
                        webView?.destroy()
                    }
                }
            }
        }
    }

    private fun parseJsEvalResult(sourceUrl: String, rawEval: String?): JsPageExtract? {
        if (rawEval.isNullOrBlank() || rawEval == "null") return null
        val unquoted = runCatching {
            if (rawEval.startsWith("\"") && rawEval.endsWith("\"")) {
                JSONObject("{\"v\":$rawEval}").optString("v")
            } else rawEval
        }.getOrDefault(rawEval)

        val obj = runCatching { JSONObject(unquoted) }.getOrNull() ?: return null
        val host = runCatching { URL(sourceUrl).host.removePrefix("www.") }.getOrDefault("Web")
        val title = obj.optString("title").trim()
        val text = obj.optString("text").trim()
        val imgArr = obj.optJSONArray("images") ?: JSONArray()
        val imgs = (0 until imgArr.length()).mapNotNull { idx ->
            val it = imgArr.optJSONObject(idx) ?: return@mapNotNull null
            val u = it.optString("url").trim()
            if (!u.startsWith("https://")) return@mapNotNull null
            ScrapedWebImage(
                id = "",
                url = u,
                alt = it.optString("alt").ifBlank { title.ifBlank { "Scientific Web Image" } },
                context = title.ifBlank { host },
                width = it.optInt("w", 480),
                height = it.optInt("h", 320),
                sourceLabel = host
            )
        }
        return JsPageExtract(sourceUrl, title, text, imgs)
    }

    private fun getText(urlStr: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 9_000
            readTimeout = 14_000
            setRequestProperty("User-Agent", "HIRADIA-Academic-PDF/1.2")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) error("HTTP $code")
            BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
