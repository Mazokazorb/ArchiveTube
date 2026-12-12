package com.mazokazorb.archivetube.data

import com.mazokazorb.archivetube.model.ArchiveItem
import com.mazokazorb.archivetube.model.FavoriteMethod
import com.mazokazorb.archivetube.model.ItemMetadata
import com.mazokazorb.archivetube.model.SearchFilters
import com.mazokazorb.archivetube.model.SortOption
import com.mazokazorb.archivetube.model.VideoFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

object ArchiveApi {
    val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .addInterceptor { chain ->
            val req = chain.request().newBuilder()
                .header("User-Agent", "ArchiveTube/1.5.4 (Android TV)")
                .build()
            chain.proceed(req)
        }
        .build()

    suspend fun search(
        filters: SearchFilters,
        page: Int = 1,
        rows: Int = 24
    ): Result<List<ArchiveItem>> {
        val queryParts = mutableListOf(filters.mediaType.apiQuery)
        val trimmed = filters.query.trim()
        if (trimmed.isNotEmpty()) {
            if (trimmed.startsWith("@") && trimmed.length > 1) {
                val handle = trimmed.removePrefix("@").replace("\"", "\\\"")
                queryParts += "(uploader:(*$handle*) OR creator:(\"$handle\") OR identifier:(*$handle*))"
            } else {
                val escaped = trimmed.replace("\"", "\\\"")
                queryParts += "(title:($escaped) OR creator:($escaped) OR subject:($escaped) OR description:($escaped) OR $escaped)"
            }
        }
        filters.collection.apiValue?.let { col ->
            queryParts += "collection:($col)"
        }
        filters.formatFilter.apiQuery?.let { fmt ->
            queryParts += fmt
        }
        val from = filters.yearFilter.from
        val to = filters.yearFilter.to
        if (from != null || to != null) {
            val fromStr = from?.toString() ?: "1890"
            val toStr = to?.toString() ?: "2030"
            queryParts += "year:[$fromStr TO $toStr]"
        }
        filters.language.apiValue?.let { lang ->
            queryParts += "language:($lang)"
        }
        return executeAdvancedSearch(queryParts.joinToString(" AND "), filters.sort.apiValue, page, rows)
    }

    suspend fun searchByProfileQuery(
        profileQuery: String,
        includeData: Boolean = true,
        page: Int = 1,
        rows: Int = 24
    ): Result<List<ArchiveItem>> {
        val clean = profileQuery.trim().removePrefix("@").trim()
        if (clean.isBlank()) return Result.success(emptyList())
        val escaped = clean.replace("\"", "\\\"")
        val compact = clean.replace(" ", "")
        val userClause = if (clean.contains("@")) {
            "uploader:\"$escaped\""
        } else {
            "(uploader:\"$escaped\" OR uploader:*$compact* OR creator:\"$escaped\" OR creator:($escaped))"
        }
        val mediaClause = if (includeData) {
            "(mediatype:(movies) OR mediatype:(data))"
        } else {
            "mediatype:(movies)"
        }
        return executeAdvancedSearch("$userClause AND $mediaClause", SortOption.ADDED.apiValue, page, rows)
    }

    suspend fun searchByUser(
        uploader: String,
        creator: String,
        byUploaderOnly: Boolean,
        includeData: Boolean = true,
        page: Int = 1,
        rows: Int = 24
    ): Result<List<ArchiveItem>> {
        val parts = mutableListOf<String>()
        if (byUploaderOnly && uploader.isNotBlank()) {
            parts += "uploader:\"${uploader.replace("\"", "\\\"")}\""
        } else {
            val sub = mutableListOf<String>()
            if (uploader.isNotBlank()) {
                sub += "uploader:\"${uploader.replace("\"", "\\\"")}\""
            }
            if (creator.isNotBlank() && !creator.equals("Internet Archive", ignoreCase = true)) {
                sub += "creator:\"${creator.replace("\"", "\\\"")}\""
            }
            if (sub.isNotEmpty()) parts += "(${sub.joinToString(" OR ")})"
        }
        if (parts.isEmpty()) return Result.success(emptyList())
        parts += if (includeData) "(mediatype:(movies) OR mediatype:(data))" else "mediatype:(movies)"
        return executeAdvancedSearch(parts.joinToString(" AND "), SortOption.POPULAR.apiValue, page, rows)
    }

    /**
     * 4 distinct methods to collect user favorites from Internet Archive:
     * 1. COLLECTION_SEARCH: advancedsearch.php?q=collection:(fav-<handle>)
     * 2. RSS_FEED: services/collection-rss.php?collection=fav-<handle>
     * 3. DISCOVER_FAV: searches fav-* collections matching handle/creator and fetches their items
     * 4. PAGE_SCRAPE: parses public HTML of /details/fav-<handle> & /details/@<handle>?tab=favorites
     */
    suspend fun fetchFavoritesByMethod(
        handle: String,
        creatorHint: String,
        method: FavoriteMethod,
        includeAllMediaTypes: Boolean
    ): Result<List<ArchiveItem>> = withContext(Dispatchers.IO) {
        val clean = handle.trim().removePrefix("@").removePrefix("fav-").trim()
        if (clean.isBlank() && creatorHint.isBlank()) return@withContext Result.success(emptyList())

        runCatching {
            when (method) {
                FavoriteMethod.COLLECTION_SEARCH -> favMethod1CollectionSearch(clean, includeAllMediaTypes)
                FavoriteMethod.RSS_FEED -> favMethod2RssFeed(clean)
                FavoriteMethod.DISCOVER_FAV -> favMethod3DiscoverCollections(clean, creatorHint, includeAllMediaTypes)
                FavoriteMethod.PAGE_SCRAPE -> favMethod4PageScrape(clean)
                FavoriteMethod.ALL -> {
                    val combined = linkedMapOf<String, ArchiveItem>()
                    listOf(
                        runCatching { favMethod1CollectionSearch(clean, includeAllMediaTypes) }.getOrDefault(emptyList()),
                        runCatching { favMethod2RssFeed(clean) }.getOrDefault(emptyList()),
                        runCatching { favMethod3DiscoverCollections(clean, creatorHint, includeAllMediaTypes) }.getOrDefault(emptyList()),
                        runCatching { favMethod4PageScrape(clean) }.getOrDefault(emptyList())
                    ).flatten().forEach { item ->
                        if (!combined.containsKey(item.identifier)) combined[item.identifier] = item
                    }
                    combined.values.toList()
                }
            }
        }
    }

    private suspend fun favMethod1CollectionSearch(
        cleanHandle: String,
        includeAllMediaTypes: Boolean
    ): List<ArchiveItem> {
        if (cleanHandle.isBlank()) return emptyList()
        val escaped = cleanHandle.replace("\"", "\\\"")
        val base = "collection:(fav-$escaped)"
        val q = if (includeAllMediaTypes) base else "$base AND (mediatype:(movies) OR mediatype:(data))"
        return executeAdvancedSearch(q, SortOption.ADDED.apiValue, page = 1, rows = 36).getOrDefault(emptyList())
    }

    private fun favMethod2RssFeed(cleanHandle: String): List<ArchiveItem> {
        if (cleanHandle.isBlank()) return emptyList()
        val encoded = URLEncoder.encode("fav-$cleanHandle", "UTF-8")
        val url = "https://archive.org/services/collection-rss.php?collection=$encoded"
        val req = Request.Builder().url(url).build()
        val xml = client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            resp.body?.string() ?: return emptyList()
        }
        val items = mutableListOf<ArchiveItem>()
        val factory = XmlPullParserFactory.newInstance()
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xml))
        var inItem = false
        var title = ""
        var link = ""
        var desc = ""
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    if (parser.name == "item") {
                        inItem = true; title = ""; link = ""; desc = ""
                    } else if (inItem) {
                        when (parser.name) {
                            "title" -> title = runCatching { parser.nextText() }.getOrDefault("")
                            "link" -> link = runCatching { parser.nextText() }.getOrDefault("")
                            "description" -> desc = runCatching { parser.nextText() }.getOrDefault("")
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "item" && inItem) {
                        val id = link.substringAfter("/details/", "").substringBefore("?").substringBefore("/")
                        if (id.isNotBlank()) {
                            items += ArchiveItem(
                                identifier = id,
                                title = title.ifBlank { id },
                                creator = "Favorito via RSS",
                                description = cleanDescription(desc)
                            )
                        }
                        inItem = false
                    }
                }
            }
            eventType = parser.next()
        }
        return items
    }

    private suspend fun favMethod3DiscoverCollections(
        cleanHandle: String,
        creatorHint: String,
        includeAllMediaTypes: Boolean
    ): List<ArchiveItem> {
        val term = cleanHandle.ifBlank { creatorHint.trim() }
        if (term.isBlank()) return emptyList()
        val qCol = "mediatype:(collection) AND identifier:(fav-*) AND (title:(\"${term.replace("\"", "")}\") OR identifier:(*${term.replace(" ", "*")}*))"
        val foundCols = executeAdvancedSearch(qCol, SortOption.POPULAR.apiValue, page = 1, rows = 3)
            .getOrDefault(emptyList())
        val targetCol = foundCols.firstOrNull()?.identifier ?: return emptyList()
        val base = "collection:($targetCol)"
        val q = if (includeAllMediaTypes) base else "$base AND (mediatype:(movies) OR mediatype:(data))"
        return executeAdvancedSearch(q, SortOption.ADDED.apiValue, page = 1, rows = 30).getOrDefault(emptyList())
    }

    private fun favMethod4PageScrape(cleanHandle: String): List<ArchiveItem> {
        if (cleanHandle.isBlank()) return emptyList()
        val encoded = URLEncoder.encode(cleanHandle, "UTF-8")
        val urls = listOf(
            "https://archive.org/details/fav-$encoded",
            "https://archive.org/details/@$encoded?tab=favorites"
        )
        val regex = Regex("""href="/details/([a-zA-Z0-9._-]+)"""")
        val foundIds = linkedSetOf<String>()
        for (u in urls) {
            val html = runCatching {
                client.newCall(Request.Builder().url(u).build()).execute().use { resp ->
                    if (resp.isSuccessful) resp.body?.string().orEmpty() else ""
                }
            }.getOrDefault("")
            if (html.isNotBlank()) {
                regex.findAll(html).forEach { match ->
                    val id = match.groupValues[1]
                    if (!id.startsWith("@") && !id.startsWith("fav-") && id.length > 2) {
                        foundIds += id
                    }
                }
            }
            if (foundIds.isNotEmpty()) break
        }
        return foundIds.take(30).map { id ->
            ArchiveItem(
                identifier = id,
                title = id.replace('_', ' '),
                creator = "Favorito de @$cleanHandle"
            )
        }
    }

    suspend fun searchUserCollections(
        uploader: String,
        creator: String,
        page: Int = 1,
        rows: Int = 24
    ): Result<List<ArchiveItem>> {
        val sub = mutableListOf<String>()
        if (uploader.isNotBlank()) {
            sub += "uploader:\"${uploader.replace("\"", "\\\"")}\""
        }
        if (creator.isNotBlank() && !creator.equals("Internet Archive", ignoreCase = true)) {
            sub += "creator:\"${creator.replace("\"", "\\\"")}\""
        }
        if (sub.isEmpty()) return Result.success(emptyList())
        val q = "mediatype:(collection) AND (${sub.joinToString(" OR ")})"
        return executeAdvancedSearch(q, SortOption.POPULAR.apiValue, page, rows)
    }

    suspend fun searchCollectionItems(
        collectionId: String,
        includeAllMediaTypes: Boolean = false,
        page: Int = 1,
        rows: Int = 24
    ): Result<List<ArchiveItem>> {
        val clean = collectionId.trim()
        if (clean.isBlank()) return Result.success(emptyList())
        val base = "collection:(\"${clean.replace("\"", "\\\"")}\")"
        val q = if (includeAllMediaTypes) base else "$base AND (mediatype:(movies) OR mediatype:(data))"
        return executeAdvancedSearch(q, SortOption.POPULAR.apiValue, page, rows)
    }

    private suspend fun executeAdvancedSearch(
        query: String,
        sort: String,
        page: Int,
        rows: Int
    ): Result<List<ArchiveItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://archive.org/advancedsearch.php".toHttpUrl().newBuilder()
                .addQueryParameter("q", query)
                .addQueryParameter("fl[]", "identifier")
                .addQueryParameter("fl[]", "title")
                .addQueryParameter("fl[]", "creator")
                .addQueryParameter("fl[]", "uploader")
                .addQueryParameter("fl[]", "year")
                .addQueryParameter("fl[]", "downloads")
                .addQueryParameter("fl[]", "mediatype")
                .addQueryParameter("fl[]", "description")
                .addQueryParameter("fl[]", "collection")
                .addQueryParameter("sort[]", sort)
                .addQueryParameter("rows", rows.toString())
                .addQueryParameter("page", page.toString())
                .addQueryParameter("output", "json")
                .build()

            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) error("HTTP ${response.code}")
                val body = response.body?.string() ?: error("Resposta vazia")
                val json = JSONObject(body)
                val docs = json.optJSONObject("response")?.optJSONArray("docs") ?: JSONArray()
                buildList {
                    for (i in 0 until docs.length()) {
                        val doc = docs.getJSONObject(i)
                        val id = doc.optString("identifier")
                        if (id.isBlank()) continue
                        add(
                            ArchiveItem(
                                identifier = id,
                                title = parseTextField(doc, "title").ifBlank { id },
                                creator = parseTextField(doc, "creator").ifBlank { "Internet Archive" },
                                uploader = parseTextField(doc, "uploader"),
                                year = parseTextField(doc, "year"),
                                downloads = doc.optLong("downloads", 0L),
                                mediatype = doc.optString("mediatype", "movies"),
                                description = cleanDescription(parseTextField(doc, "description")),
                                collections = parseListField(doc, "collection")
                            )
                        )
                    }
                }
            }
        }
    }

    suspend fun getItemMetadata(identifier: String): Result<ItemMetadata> = withContext(Dispatchers.IO) {
        runCatching {
            val encodedId = URLEncoder.encode(identifier, "UTF-8")
            val url = "https://archive.org/metadata/$encodedId"
            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) error("HTTP ${response.code}")
                val body = response.body?.string() ?: error("Metadados vazios")
                val json = JSONObject(body)
                val meta = json.optJSONObject("metadata") ?: JSONObject()
                val filesArr = json.optJSONArray("files") ?: JSONArray()

                val videoExtensions = listOf(".ia.mp4", ".mp4", ".mkv", ".webm", ".m4v", ".mov", ".ogv", ".avi", ".flv", ".mpg", ".mpeg", ".3gp")
                val playable = mutableListOf<VideoFile>()

                for (i in 0 until filesArr.length()) {
                    val f = filesArr.optJSONObject(i) ?: continue
                    val name = f.optString("name")
                    val lower = name.lowercase()
                    val matchedExt = videoExtensions.firstOrNull { lower.endsWith(it) } ?: continue
                    if (lower.contains(".thumbs/") || lower.endsWith("_thumb.mp4")) continue

                    val extLabel = matchedExt.removePrefix(".").uppercase()
                    val format = f.optString("format", "")
                    val size = f.optString("size", "0").toLongOrNull() ?: 0L
                    val height = f.optString("height", "").toIntOrNull()
                    val is512 = lower.contains("512kb")

                    val label = buildString {
                        if (height != null && height > 0) {
                            append("${height}p ")
                        } else if (is512) {
                            append("SD 512kb ")
                        }
                        append(extLabel)
                        if (size > 0) {
                            append(" (${formatSize(size)})")
                        }
                    }.trim()

                    val encodedPath = name.split("/").joinToString("/") { seg ->
                        URLEncoder.encode(seg, "UTF-8").replace("+", "%20")
                    }
                    val fileUrl = "https://archive.org/download/$encodedId/$encodedPath"

                    playable += VideoFile(
                        name = name,
                        extension = extLabel,
                        label = label,
                        format = format,
                        sizeBytes = size,
                        url = fileUrl
                    )
                }

                val sorted = playable.sortedWith(
                    compareByDescending<VideoFile> { it.extension == "MP4" }
                        .thenByDescending { it.extension == "IA.MP4" }
                        .thenBy { it.name.lowercase() }
                )

                ItemMetadata(
                    identifier = identifier,
                    title = parseTextField(meta, "title").ifBlank { identifier },
                    creator = parseTextField(meta, "creator").ifBlank { "Internet Archive" },
                    uploader = parseTextField(meta, "uploader"),
                    year = parseTextField(meta, "year"),
                    description = cleanDescription(parseTextField(meta, "description")),
                    collections = parseListField(meta, "collection"),
                    files = sorted
                )
            }
        }
    }

    fun deriveCandidateHandles(uploader: String, creator: String): List<String> {
        val list = mutableListOf<String>()
        if (uploader.isNotBlank()) {
            val prefix = uploader.substringBefore("@").trim()
            if (prefix.isNotBlank()) list += prefix
        }
        if (creator.isNotBlank() && !creator.equals("Internet Archive", ignoreCase = true)) {
            val slug = creator.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
            if (slug.isNotBlank() && slug !in list) list += slug
        }
        return list
    }

    private fun cleanDescription(raw: String): String {
        return raw
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("</p>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<[^>]*>"), " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace(Regex("[ \\t]+"), " ")
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()
    }

    private fun parseTextField(obj: JSONObject, key: String): String {
        val v = obj.opt(key) ?: return ""
        return when (v) {
            is JSONArray -> (0 until v.length()).mapNotNull { v.optString(it).takeIf(String::isNotBlank) }.joinToString(", ")
            else -> v.toString().takeIf { it != "null" } ?: ""
        }
    }

    private fun parseListField(obj: JSONObject, key: String): List<String> {
        val v = obj.opt(key) ?: return emptyList()
        return when (v) {
            is JSONArray -> (0 until v.length()).mapNotNull { v.optString(it).takeIf(String::isNotBlank) }
            else -> v.toString().takeIf { it.isNotBlank() && it != "null" }?.let { listOf(it) } ?: emptyList()
        }
    }

    private fun formatSize(bytes: Long): String {
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1024.0) {
            String.format("%.1f GB", mb / 1024.0)
        } else {
            String.format("%.0f MB", mb.coerceAtLeast(1.0))
        }
    }
}
