package com.micka.simpleiptv

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.util.Log
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import java.io.Serializable
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

// --- NEW DATA MODELS ---

data class PlaylistAccountInfo(
    val status: String,
    val createdAt: Long?,
    val expDate: Long?,
    val isTrial: Boolean,
    val activeCons: String,
    val maxConnections: String,
    val serverUrl: String,
    val timezone: String,
    val allowedFormats: List<String>,
    val username: String
)

data class VodItem(
    val streamId: String,
    val name: String,
    val streamUrl: String,
    val category: String,
    val posterUrl: String?,
    val rating: String,
    val addedTimestamp: Long,
    val containerExtension: String
) : Serializable {
    companion object {
        private const val serialVersionUID = 1L
    }
}

data class VodInfo(
    val plot: String,
    val cast: String,
    val director: String,
    val genre: String,
    val releaseDate: String,
    val duration: String,
    val durationSecs: Long = 0L,
    val rating: String,
    val backdropUrl: String?,
    val posterUrl: String?,
    val containerExtension: String?,
    val youtubeTrailer: String = ""
)

data class SeriesItem(
    val seriesId: String,
    val name: String,
    val category: String,
    val coverUrl: String?,
    val plot: String,
    val cast: String,
    val director: String,
    val genre: String,
    val releaseDate: String,
    val rating: String,
    val lastModified: Long,
    val youtubeTrailer: String? = null
) : Serializable {
    companion object {
        private const val serialVersionUID = 1L
    }
}

data class EpisodeItem(
    val id: String,
    val episodeNum: Int,
    val seasonNum: Int,
    val title: String,
    val streamUrl: String,
    val containerExtension: String,
    val posterUrl: String?,
    val plot: String,
    val duration: String,
    val durationSecs: Long = 0L,
    val seriesName: String
)

data class SeriesInfo(
    val plot: String,
    val cast: String,
    val director: String,
    val genre: String,
    val releaseDate: String,
    val rating: String,
    val backdropUrl: String?,
    val coverUrl: String?,
    val youtubeTrailer: String = "",
    val seasons: Map<Int, List<EpisodeItem>>
)

data class OfflineMediaItem(
    val id: String,
    val type: String, // "RECORDING", "MOVIE", "EPISODE"
    val playlistId: String,
    val title: String,
    val subtitle: String,
    val filePath: String,
    val posterUrl: String?,
    val createdAtMs: Long,
    val durationSec: Long,
    val sizeBytes: Long,
    val sourceKey: String
)

data class ActiveTransfer(
    val id: String,
    val sourceKey: String,
    val type: String, // "RECORDING", "MOVIE", "EPISODE"
    val title: String,
    val subtitle: String,
    val bytesWritten: Long,
    val totalBytes: Long, // -1L if unknown/live
    val elapsedSec: Long,
    val isRecording: Boolean,
    val isPaused: Boolean = false,
    val isQueued: Boolean = false,
    val playlistId: String = ""
)

data class ActorProfileInfo(
    val photoUrl: String? = null,
    val bio: String? = null
)

data class VodPlaybackRequest(
    val title: String,
    val subtitle: String,
    val uri: String,
    val mediaKey: String,
    val posterUrl: String? = null,
    val queue: List<VodPlaybackRequest> = emptyList(),
    val currentIndex: Int = 0,
    val returnScreen: String = "CHANNELS",
    val seriesId: String? = null
)

// --- SHARED HELPERS ---

val ADULT_KEYWORDS = listOf("xxx", "adult", "18+", "porn", "x-rated", "nsfw", "for adults")

fun isAdultContent(category: String, name: String): Boolean {
    val catLower = category.lowercase(Locale.US)
    val nameLower = name.lowercase(Locale.US)
    return ADULT_KEYWORDS.any { catLower.contains(it) || nameLower.contains(it) }
}

fun formatUniversalDateTime(ms: Long): String {
    return SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(Date(ms))
}

fun formatDuration(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0L)
    val h = safe / 3600
    val m = (safe % 3600) / 60
    val s = safe % 60
    return if (h > 0) {
        String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.US, "%02d:%02d", m, s)
    }
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
        mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
        else -> String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
    }
}

fun cleanBaseUrl(url: String): String = if (url.endsWith("/")) url.dropLast(1) else url

fun openHttpConnection(
    urlStr: String,
    connectTimeoutMs: Int = 15000,
    readTimeoutMs: Int = 30000,
    headers: Map<String, String> = emptyMap()
): HttpURLConnection {
    var currentUrl = urlStr
    var redirects = 0
    while (redirects < 5) {
        val url = URL(currentUrl)
        val conn = url.openConnection() as HttpURLConnection
        conn.connectTimeout = connectTimeoutMs
        conn.readTimeout = readTimeoutMs
        conn.instanceFollowRedirects = false
        conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) SimpleIPTV/1.0")
        headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
        conn.connect()

        val code = conn.responseCode
        if (code == HttpURLConnection.HTTP_MOVED_TEMP ||
            code == HttpURLConnection.HTTP_MOVED_PERM ||
            code == HttpURLConnection.HTTP_SEE_OTHER ||
            code == 307 || code == 308
        ) {
            val location = conn.getHeaderField("Location")
            conn.disconnect()
            if (location.isNullOrBlank()) {
                throw Exception("HTTP redirect $code without Location header")
            }
            currentUrl = URL(url, location).toString()
            redirects++
        } else {
            return conn
        }
    }
    throw Exception("Too many HTTP redirects")
}

suspend fun httpGetText(
    urlStr: String,
    connectTimeoutMs: Int = 15000,
    readTimeoutMs: Int = 30000
): String = withContext(Dispatchers.IO) {
    val conn = openHttpConnection(urlStr, connectTimeoutMs, readTimeoutMs)
    try {
        val code = conn.responseCode
        if (code !in 200..299) {
            throw Exception("HTTP error $code")
        }
        conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    } finally {
        conn.disconnect()
    }
}

private fun parseNullableLong(obj: JSONObject, key: String): Long? {
    if (!obj.has(key) || obj.isNull(key)) return null
    val raw = obj.optString(key, "").trim()
    if (raw.isEmpty() || raw.equals("null", ignoreCase = true) || raw == "0") return null
    return raw.toLongOrNull()?.takeIf { it > 0L }
}

private fun parseAccountInfoJson(rawJson: String, fallbackUrl: String, fallbackUser: String): PlaylistAccountInfo? {
    return try {
        val json = JSONObject(rawJson)
        val userInfo = json.optJSONObject("user_info") ?: return null
        val serverInfo = json.optJSONObject("server_info")

        val status = userInfo.optString("status", "Unknown").ifBlank { "Unknown" }
        val createdAt = parseNullableLong(userInfo, "created_at")
        val expDate = parseNullableLong(userInfo, "exp_date")
        val isTrialRaw = userInfo.optString("is_trial", "0").trim()
        val isTrial = isTrialRaw == "1" || isTrialRaw.equals("true", ignoreCase = true)
        val activeCons = userInfo.optString("active_cons", "0").ifBlank { "0" }
        val maxConnections = userInfo.optString("max_connections", "-").ifBlank { "-" }
        val username = userInfo.optString("username", fallbackUser).ifBlank { fallbackUser }

        val allowedFormats = mutableListOf<String>()
        val formatsArr = userInfo.optJSONArray("allowed_output_formats")
        if (formatsArr != null) {
            for (i in 0 until formatsArr.length()) {
                val fmt = formatsArr.optString(i, "").trim()
                if (fmt.isNotEmpty()) allowedFormats.add(fmt)
            }
        }

        val serverHost = serverInfo?.optString("url", "")?.takeIf { it.isNotBlank() }
            ?: try { URL(fallbackUrl).host } catch (_: Exception) { fallbackUrl }
        val timezone = serverInfo?.optString("timezone", "") ?: ""

        PlaylistAccountInfo(
            status = status,
            createdAt = createdAt,
            expDate = expDate,
            isTrial = isTrial,
            activeCons = activeCons,
            maxConnections = maxConnections,
            serverUrl = serverHost,
            timezone = timezone,
            allowedFormats = allowedFormats,
            username = username
        )
    } catch (e: Exception) {
        Log.e("IPTV_ERROR", "Failed to parse account info", e)
        null
    }
}

private fun extractBackdropUrl(info: JSONObject?): String? {
    if (info == null) return null
    val arr = info.optJSONArray("backdrop_path")
    if (arr != null && arr.length() > 0) {
        val first = arr.optString(0, "").trim()
        if (first.isNotEmpty() && !first.equals("null", ignoreCase = true)) return first
    }
    val str = info.optString("backdrop_path", "").trim()
    if (str.isNotEmpty() && !str.equals("null", ignoreCase = true) && !str.startsWith("[")) {
        return str
    }
    return null
}

private fun cleanJsonString(obj: JSONObject?, key: String): String {
    if (obj == null || !obj.has(key) || obj.isNull(key)) return ""
    val value = obj.optString(key, "").trim()
    return if (value.equals("null", ignoreCase = true)) "" else value
}

// --- XTREAM API FETCHERS & CACHING ---

suspend fun fetchPlaylistAccountInfo(
    context: Context,
    playlist: Playlist,
    forceRefresh: Boolean = false
): PlaylistAccountInfo? = withContext(Dispatchers.IO) {
    if (playlist.type != "XTREAM") return@withContext null

    val cacheFile = File(context.filesDir, "${playlist.id}_info.json")
    val cacheAgeMs = System.currentTimeMillis() - cacheFile.lastModified()
    if (!forceRefresh && cacheFile.exists() && cacheAgeMs < 5 * 60 * 1000L) {
        try {
            val cachedText = cacheFile.readText(Charsets.UTF_8)
            val parsed = parseAccountInfoJson(cachedText, playlist.url, playlist.username)
            if (parsed != null) return@withContext parsed
        } catch (_: Exception) {
            cacheFile.delete()
        }
    }

    try {
        val baseUrl = cleanBaseUrl(playlist.url)
        val apiUrl = "$baseUrl/player_api.php?username=${playlist.username}&password=${playlist.password}"
        val rawJson = httpGetText(apiUrl)
        val parsed = parseAccountInfoJson(rawJson, playlist.url, playlist.username)
        if (parsed != null) {
            try {
                cacheFile.writeText(rawJson, Charsets.UTF_8)
            } catch (_: Exception) {
            }
            return@withContext parsed
        }
    } catch (e: Exception) {
        Log.e("IPTV_ERROR", "Failed to fetch account info", e)
        if (cacheFile.exists()) {
            try {
                return@withContext parseAccountInfoJson(
                    cacheFile.readText(Charsets.UTF_8),
                    playlist.url,
                    playlist.username
                )
            } catch (_: Exception) {
            }
        }
    }
    null
}

suspend fun loadOrFetchVodMovies(
    context: Context,
    playlist: Playlist,
    fallbackM3uChannels: List<Channel>,
    forceRefresh: Boolean = false
): List<VodItem> = withContext(Dispatchers.IO) {
    if (playlist.type != "XTREAM") {
        val videoExts = listOf(".mp4", ".mkv", ".avi", ".mov", ".m4v")
        return@withContext fallbackM3uChannels.filter { ch ->
            val urlLower = ch.streamUrl.lowercase(Locale.US)
            val catLower = ch.category.lowercase(Locale.US)
            urlLower.contains("/movie/") ||
                videoExts.any { urlLower.substringBefore("?").endsWith(it) } ||
                catLower.contains("movie") ||
                catLower.contains("vod") ||
                catLower.contains("film")
        }.mapIndexed { idx, ch ->
            val ext = ch.streamUrl.substringBefore("?").substringAfterLast(".", "mp4").lowercase(Locale.US)
                .takeIf { it.length in 2..4 } ?: "mp4"
            VodItem(
                streamId = "m3u_${ch.name.hashCode()}_$idx",
                name = ch.name,
                streamUrl = ch.streamUrl,
                category = ch.category.ifBlank { "OTHER" },
                posterUrl = ch.logoUrl,
                rating = "",
                addedTimestamp = 0L,
                containerExtension = ext
            )
        }
    }

    val prefs = context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE)
    val cacheFile = File(context.filesDir, "${playlist.id}_vod.dat")
    val lastParse = prefs.getLong("LAST_VOD_PARSE_${playlist.id}", 0L)
    val updateInterval = getUpdateInterval(context, playlist.id)
    val isCacheValid = !forceRefresh && updateInterval != 0L && (System.currentTimeMillis() - lastParse) < updateInterval

    if (isCacheValid && cacheFile.exists()) {
        try {
            ObjectInputStream(cacheFile.inputStream()).use {
                @Suppress("UNCHECKED_CAST")
                val cached = it.readObject() as List<VodItem>
                if (cached.isNotEmpty()) return@withContext cached
            }
        } catch (e: Exception) {
            cacheFile.delete()
            e.printStackTrace()
        }
    }

    val baseUrl = cleanBaseUrl(playlist.url)
    val apiUrl = "$baseUrl/player_api.php?username=${playlist.username}&password=${playlist.password}"
    val catJson = httpGetText("$apiUrl&action=get_vod_categories", readTimeoutMs = 30000)
    val streamsJson = httpGetText("$apiUrl&action=get_vod_streams", readTimeoutMs = 45000)

    val categoryMap = mutableMapOf<String, String>()
    val categoryOrder = mutableListOf<String>()
    try {
        val categoriesArray = JSONArray(catJson)
        for (i in 0 until categoriesArray.length()) {
            val catObj = categoriesArray.optJSONObject(i) ?: continue
            val id = catObj.optString("category_id")
            val name = catObj.optString("category_name", "OTHER").trim().ifBlank { "OTHER" }
            categoryMap[id] = name
            if (!categoryOrder.contains(name)) categoryOrder.add(name)
        }
    } catch (e: Exception) {
        Log.e("IPTV_ERROR", "Failed parsing VOD categories", e)
    }

    val items = mutableListOf<VodItem>()
    val streamsArray = JSONArray(streamsJson)
    for (i in 0 until streamsArray.length()) {
        val obj = streamsArray.optJSONObject(i) ?: continue
        val streamId = obj.optString("stream_id", "").trim()
        if (streamId.isEmpty()) continue
        val name = obj.optString("name", "Unknown Movie").trim().ifBlank { "Unknown Movie" }
        val categoryId = obj.optString("category_id", "")
        val categoryName = categoryMap[categoryId] ?: "OTHER"
        val poster = cleanJsonString(obj, "stream_icon").takeIf { it.isNotBlank() }
        val ext = cleanJsonString(obj, "container_extension").ifBlank { "mp4" }
        val rating = cleanJsonString(obj, "rating")
        val added = obj.optString("added", "0").toLongOrNull() ?: 0L
        val streamUrl = "$baseUrl/movie/${playlist.username}/${playlist.password}/$streamId.$ext"

        items.add(
            VodItem(
                streamId = streamId,
                name = name,
                streamUrl = streamUrl,
                category = categoryName,
                posterUrl = poster,
                rating = rating,
                addedTimestamp = added,
                containerExtension = ext
            )
        )
    }

    val sorted = items.sortedBy { item ->
        val idx = categoryOrder.indexOf(item.category)
        if (idx == -1) Int.MAX_VALUE else idx
    }

    if (sorted.isNotEmpty()) {
        try {
            ObjectOutputStream(cacheFile.outputStream()).use { it.writeObject(sorted) }
            prefs.edit { putLong("LAST_VOD_PARSE_${playlist.id}", System.currentTimeMillis()) }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    sorted
}

suspend fun fetchVodInfo(playlist: Playlist, vodId: String): VodInfo? = withContext(Dispatchers.IO) {
    if (playlist.type != "XTREAM" || vodId.startsWith("m3u_")) return@withContext null
    try {
        val baseUrl = cleanBaseUrl(playlist.url)
        val url = "$baseUrl/player_api.php?username=${playlist.username}&password=${playlist.password}&action=get_vod_info&vod_id=$vodId"
        val response = httpGetText(url)
        val json = JSONObject(response)
        val info = json.optJSONObject("info")
        val movieData = json.optJSONObject("movie_data")

        val plot = cleanJsonString(info, "plot").ifBlank { cleanJsonString(info, "description") }
        val cast = cleanJsonString(info, "cast").ifBlank { cleanJsonString(info, "actors") }
        val director = cleanJsonString(info, "director")
        val genre = cleanJsonString(info, "genre")
        val releaseDate = cleanJsonString(info, "releasedate").ifBlank { cleanJsonString(info, "release_date") }
        val duration = cleanJsonString(info, "duration")
        val durationSecs = info?.optString("duration_secs", "")?.toLongOrNull()
            ?: info?.optLong("duration_secs", 0L)?.takeIf { it > 0L }
            ?: 0L
        val rawRating = cleanJsonString(info, "rating")
        val rating = if (rawRating.isBlank() || rawRating == "0" || rawRating.toFloatOrNull() == 0f) {
            cleanJsonString(info, "rating_5based").ifBlank { rawRating }
        } else {
            rawRating
        }
        val backdrop = extractBackdropUrl(info)
        val poster = cleanJsonString(info, "movie_image").ifBlank { cleanJsonString(info, "cover_big") }.takeIf { it.isNotBlank() }
        val ext = cleanJsonString(movieData, "container_extension").takeIf { it.isNotBlank() }
        val youtubeTrailer = cleanJsonString(info, "youtube_trailer")

        VodInfo(
            plot = plot,
            cast = cast,
            director = director,
            genre = genre,
            releaseDate = releaseDate,
            duration = duration,
            durationSecs = durationSecs,
            rating = rating,
            backdropUrl = backdrop,
            posterUrl = poster,
            containerExtension = ext,
            youtubeTrailer = youtubeTrailer
        )
    } catch (e: Exception) {
        Log.e("IPTV_ERROR", "Failed to fetch VOD info", e)
        null
    }
}

suspend fun loadOrFetchSeries(
    context: Context,
    playlist: Playlist,
    forceRefresh: Boolean = false
): List<SeriesItem> = withContext(Dispatchers.IO) {
    if (playlist.type != "XTREAM") {
        return@withContext emptyList()
    }

    val prefs = context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE)
    val cacheFile = File(context.filesDir, "${playlist.id}_series.dat")
    val lastParse = prefs.getLong("LAST_SERIES_PARSE_${playlist.id}", 0L)
    val updateInterval = getUpdateInterval(context, playlist.id)
    val isCacheValid = !forceRefresh && updateInterval != 0L && (System.currentTimeMillis() - lastParse) < updateInterval

    if (isCacheValid && cacheFile.exists()) {
        try {
            ObjectInputStream(cacheFile.inputStream()).use {
                @Suppress("UNCHECKED_CAST")
                val cached = it.readObject() as List<SeriesItem>
                if (cached.isNotEmpty()) return@withContext cached
            }
        } catch (e: Exception) {
            cacheFile.delete()
            e.printStackTrace()
        }
    }

    val baseUrl = cleanBaseUrl(playlist.url)
    val apiUrl = "$baseUrl/player_api.php?username=${playlist.username}&password=${playlist.password}"
    val catJson = httpGetText("$apiUrl&action=get_series_categories", readTimeoutMs = 30000)
    val seriesJson = httpGetText("$apiUrl&action=get_series", readTimeoutMs = 45000)

    val categoryMap = mutableMapOf<String, String>()
    val categoryOrder = mutableListOf<String>()
    try {
        val categoriesArray = JSONArray(catJson)
        for (i in 0 until categoriesArray.length()) {
            val catObj = categoriesArray.optJSONObject(i) ?: continue
            val id = catObj.optString("category_id")
            val name = catObj.optString("category_name", "OTHER").trim().ifBlank { "OTHER" }
            categoryMap[id] = name
            if (!categoryOrder.contains(name)) categoryOrder.add(name)
        }
    } catch (e: Exception) {
        Log.e("IPTV_ERROR", "Failed parsing series categories", e)
    }

    val items = mutableListOf<SeriesItem>()
    val seriesArray = JSONArray(seriesJson)
    for (i in 0 until seriesArray.length()) {
        val obj = seriesArray.optJSONObject(i) ?: continue
        val seriesId = obj.optString("series_id", "").trim()
        if (seriesId.isEmpty()) continue
        val name = obj.optString("name", "Unknown Series").trim().ifBlank { "Unknown Series" }
        val categoryId = obj.optString("category_id", "")
        val categoryName = categoryMap[categoryId] ?: "OTHER"
        val cover = cleanJsonString(obj, "cover").takeIf { it.isNotBlank() }
        val plot = cleanJsonString(obj, "plot")
        val cast = cleanJsonString(obj, "cast")
        val director = cleanJsonString(obj, "director")
        val genre = cleanJsonString(obj, "genre")
        val releaseDate = cleanJsonString(obj, "releaseDate").ifBlank { cleanJsonString(obj, "release_date") }
        val rating = cleanJsonString(obj, "rating")
        val lastModified = obj.optString("last_modified", "0").toLongOrNull() ?: 0L
        val youtubeTrailer = cleanJsonString(obj, "youtube_trailer").takeIf { it.isNotBlank() }

        items.add(
            SeriesItem(
                seriesId = seriesId,
                name = name,
                category = categoryName,
                coverUrl = cover,
                plot = plot,
                cast = cast,
                director = director,
                genre = genre,
                releaseDate = releaseDate,
                rating = rating,
                lastModified = lastModified,
                youtubeTrailer = youtubeTrailer
            )
        )
    }

    val sorted = items.sortedBy { item ->
        val idx = categoryOrder.indexOf(item.category)
        if (idx == -1) Int.MAX_VALUE else idx
    }

    if (sorted.isNotEmpty()) {
        try {
            ObjectOutputStream(cacheFile.outputStream()).use { it.writeObject(sorted) }
            prefs.edit { putLong("LAST_SERIES_PARSE_${playlist.id}", System.currentTimeMillis()) }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    sorted
}

suspend fun fetchSeriesInfo(playlist: Playlist, series: SeriesItem): SeriesInfo? = withContext(Dispatchers.IO) {
    if (playlist.type != "XTREAM") return@withContext null
    try {
        val baseUrl = cleanBaseUrl(playlist.url)
        val url = "$baseUrl/player_api.php?username=${playlist.username}&password=${playlist.password}&action=get_series_info&series_id=${series.seriesId}"
        val response = httpGetText(url, readTimeoutMs = 30000)
        val json = JSONObject(response)
        val info = json.optJSONObject("info")

        val plot = cleanJsonString(info, "plot").ifBlank { series.plot }
        val cast = cleanJsonString(info, "cast").ifBlank { series.cast }
        val director = cleanJsonString(info, "director").ifBlank { series.director }
        val genre = cleanJsonString(info, "genre").ifBlank { series.genre }
        val releaseDate = cleanJsonString(info, "releaseDate")
            .ifBlank { cleanJsonString(info, "release_date") }
            .ifBlank { series.releaseDate }
        val rating = cleanJsonString(info, "rating").ifBlank { series.rating }
        val backdrop = extractBackdropUrl(info)
        val cover = cleanJsonString(info, "cover").takeIf { it.isNotBlank() } ?: series.coverUrl
        val youtubeTrailer = cleanJsonString(info, "youtube_trailer")
            .ifBlank { series.youtubeTrailer.orEmpty() }

        val seasonsMap = mutableMapOf<Int, MutableList<EpisodeItem>>()

        fun parseEpisodeObject(epObj: JSONObject, fallbackSeason: Int) {
            val epId = epObj.optString("id", "").trim()
            if (epId.isEmpty()) return
            val seasonNum = epObj.optString("season", "").toIntOrNull() ?: fallbackSeason
            val epNum = epObj.optString("episode_num", "").toIntOrNull()
                ?: ((seasonsMap[seasonNum]?.size ?: 0) + 1)
            val ext = cleanJsonString(epObj, "container_extension").ifBlank { "mp4" }
            val title = cleanJsonString(epObj, "title").ifBlank { "Episode $epNum" }
            val epInfo = epObj.optJSONObject("info")
            val epPoster = cleanJsonString(epInfo, "movie_image")
                .ifBlank { cleanJsonString(epObj, "movie_image") }
                .takeIf { it.isNotBlank() } ?: cover
            val epPlot = cleanJsonString(epInfo, "plot").ifBlank { cleanJsonString(epObj, "plot") }
            val epDuration = cleanJsonString(epInfo, "duration").ifBlank { cleanJsonString(epObj, "duration") }
            val epDurationSecs = epInfo?.optString("duration_secs", "")?.toLongOrNull()
                ?: epInfo?.optLong("duration_secs", 0L)?.takeIf { it > 0L }
                ?: epObj.optString("duration_secs", "").toLongOrNull()
                ?: epObj.optLong("duration_secs", 0L).takeIf { it > 0L }
                ?: 0L
            val streamUrl = "$baseUrl/series/${playlist.username}/${playlist.password}/$epId.$ext"

            val item = EpisodeItem(
                id = epId,
                episodeNum = epNum,
                seasonNum = seasonNum,
                title = title,
                streamUrl = streamUrl,
                containerExtension = ext,
                posterUrl = epPoster,
                plot = epPlot,
                duration = epDuration,
                durationSecs = epDurationSecs,
                seriesName = series.name
            )
            seasonsMap.getOrPut(seasonNum) { mutableListOf() }.add(item)
        }

        val episodesObj = json.optJSONObject("episodes")
        if (episodesObj != null) {
            val keys = episodesObj.keys()
            while (keys.hasNext()) {
                val seasonKey = keys.next()
                val seasonNum = seasonKey.toIntOrNull() ?: 1
                val epArr = episodesObj.optJSONArray(seasonKey) ?: continue
                for (i in 0 until epArr.length()) {
                    val epObj = epArr.optJSONObject(i) ?: continue
                    parseEpisodeObject(epObj, seasonNum)
                }
            }
        } else {
            val episodesArr = json.optJSONArray("episodes")
            if (episodesArr != null) {
                for (i in 0 until episodesArr.length()) {
                    val elem = episodesArr.opt(i)
                    if (elem is JSONArray) {
                        for (j in 0 until elem.length()) {
                            val epObj = elem.optJSONObject(j) ?: continue
                            parseEpisodeObject(epObj, i + 1)
                        }
                    } else if (elem is JSONObject) {
                        parseEpisodeObject(elem, 1)
                    }
                }
            }
        }

        val sortedSeasons = seasonsMap.entries
            .sortedBy { it.key }
            .associate { entry -> entry.key to entry.value.sortedBy { it.episodeNum } }

        SeriesInfo(
            plot = plot,
            cast = cast,
            director = director,
            genre = genre,
            releaseDate = releaseDate,
            rating = rating,
            backdropUrl = backdrop,
            coverUrl = cover,
            youtubeTrailer = youtubeTrailer,
            seasons = sortedSeasons
        )
    } catch (e: Exception) {
        Log.e("IPTV_ERROR", "Failed to fetch series info", e)
        null
    }
}

// --- VOD / SERIES PREFERENCES & RESUME POSITION ---

fun loadVodFavorites(context: Context, playlistId: String): List<String> {
    val prefs = context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE)
    val str = prefs.getString("VOD_FAVS_$playlistId", "") ?: ""
    return if (str.isEmpty()) emptyList() else str.split("|||")
}

fun saveVodFavorites(context: Context, playlistId: String, favorites: List<String>) {
    context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE).edit {
        putString("VOD_FAVS_$playlistId", favorites.joinToString("|||"))
    }
}

fun loadSeriesFavorites(context: Context, playlistId: String): List<String> {
    val prefs = context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE)
    val str = prefs.getString("SERIES_FAVS_$playlistId", "") ?: ""
    return if (str.isEmpty()) emptyList() else str.split("|||")
}

fun saveSeriesFavorites(context: Context, playlistId: String, favorites: List<String>) {
    context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE).edit {
        putString("SERIES_FAVS_$playlistId", favorites.joinToString("|||"))
    }
}

fun getVodPosition(context: Context, mediaKey: String): Long {
    return context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE)
        .getLong("VOD_POS_${mediaKey.hashCode()}", 0L)
}

fun saveVodPosition(context: Context, mediaKey: String, positionMs: Long) {
    context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE).edit {
        putLong("VOD_POS_${mediaKey.hashCode()}", positionMs.coerceAtLeast(0L))
    }
}

fun getVodDuration(context: Context, mediaKey: String): Long {
    return context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE)
        .getLong("VOD_DUR_${mediaKey.hashCode()}", 0L)
}

fun saveVodDuration(context: Context, mediaKey: String, durationMs: Long) {
    if (durationMs <= 0L) return
    context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE).edit {
        putLong("VOD_DUR_${mediaKey.hashCode()}", durationMs)
    }
}

fun getVodLastWatchedAt(context: Context, mediaKey: String): Long {
    return context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE)
        .getLong("VOD_LAST_AT_${mediaKey.hashCode()}", 0L)
}

fun saveVodLastWatchedAt(context: Context, mediaKey: String, timestampMs: Long) {
    context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE).edit {
        putLong("VOD_LAST_AT_${mediaKey.hashCode()}", timestampMs)
    }
}

fun getSeriesLastSeason(context: Context, seriesId: String): Int? {
    val valInt = context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE)
        .getInt("SERIES_LAST_SEASON_${seriesId.hashCode()}", -1)
    return if (valInt >= 0) valInt else null
}

fun saveSeriesLastSeason(context: Context, seriesId: String, season: Int) {
    context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE).edit {
        putInt("SERIES_LAST_SEASON_${seriesId.hashCode()}", season)
    }
}

fun loadContinueWatchingMovies(context: Context): List<String> {
    val raw = context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE)
        .getString("CW_MOVIES", "") ?: ""
    return if (raw.isBlank()) emptyList() else raw.split("|||").filter { it.isNotBlank() }
}

fun updateContinueWatchingMovie(context: Context, streamId: String, posMs: Long, durMs: Long) {
    if (streamId.isBlank()) return
    val isFinished = durMs > 0L && posMs >= (durMs - 5_000L).coerceAtLeast(1L)
    val current = loadContinueWatchingMovies(context).filter { it != streamId }.toMutableList()
    if (!isFinished && posMs > 0L) {
        current.add(0, streamId)
    }
    context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE).edit {
        putString("CW_MOVIES", current.take(200).joinToString("|||"))
    }
}

fun loadContinueWatchingSeries(context: Context): List<String> {
    val raw = context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE)
        .getString("CW_SERIES", "") ?: ""
    return if (raw.isBlank()) emptyList() else raw.split("|||").filter { it.isNotBlank() }
}

fun markContinueWatchingSeries(context: Context, seriesId: String) {
    if (seriesId.isBlank()) return
    val current = loadContinueWatchingSeries(context).filter { it != seriesId }.toMutableList()
    current.add(0, seriesId)
    context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE).edit {
        putString("CW_SERIES", current.take(200).joinToString("|||"))
    }
}

fun parseDurationToMs(rawDuration: String, durationSecs: Long = 0L): Long {
    if (durationSecs > 0L) return durationSecs * 1000L
    val trimmed = rawDuration.trim()
    if (trimmed.isEmpty() || trimmed == "0" || trimmed.equals("null", ignoreCase = true)) return 0L
    if (trimmed == "00:00:00" || trimmed == "0:00:00" || trimmed == "00:00") return 0L
    if (trimmed.contains(":")) {
        val parts = trimmed.split(":").mapNotNull { it.trim().toLongOrNull() }
        val totalSecs = when (parts.size) {
            3 -> parts[0] * 3600L + parts[1] * 60L + parts[2]
            2 -> parts[0] * 60L + parts[1]
            else -> 0L
        }
        return (totalSecs * 1000L).coerceAtLeast(0L)
    }
    val numeric = trimmed.toLongOrNull() ?: return 0L
    if (numeric <= 0L) return 0L
    return if (numeric > 500L) numeric * 1000L else numeric * 60_000L
}

// --- VOD CAST CACHE (for actor filmography lookup) ---

private val vodCastCache = ConcurrentHashMap<String, String>()
@Volatile
private var vodCastCacheLoaded = false

fun loadVodCastCache(context: Context): Map<String, String> {
    if (!vodCastCacheLoaded) {
        synchronized(vodCastCache) {
            if (!vodCastCacheLoaded) {
                try {
                    val file = File(context.applicationContext.filesDir, "vod_cast_cache.json")
                    if (file.exists()) {
                        val json = JSONObject(file.readText(Charsets.UTF_8))
                        val keys = json.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            val v = json.optString(k, "").trim()
                            if (v.isNotEmpty()) vodCastCache[k] = v
                        }
                    }
                } catch (e: Exception) {
                    Log.e("IPTV_ERROR", "Failed loading VOD cast cache", e)
                }
                vodCastCacheLoaded = true
            }
        }
    }
    return vodCastCache
}

fun recordVodCast(context: Context, streamId: String, castCsv: String) {
    val cleaned = castCsv.trim()
    if (streamId.isBlank() || cleaned.isEmpty() || cleaned.equals("null", ignoreCase = true)) return
    loadVodCastCache(context)
    val prev = vodCastCache.put(streamId, cleaned)
    if (prev == cleaned) return
    try {
        val obj = JSONObject()
        vodCastCache.forEach { (k, v) -> obj.put(k, v) }
        File(context.applicationContext.filesDir, "vod_cast_cache.json").writeText(obj.toString(), Charsets.UTF_8)
    } catch (e: Exception) {
        Log.e("IPTV_ERROR", "Failed saving VOD cast cache", e)
    }
}

// --- ACTOR PROFILE PHOTO & BIO (Wikipedia public REST API) ---

private val actorProfileCache = ConcurrentHashMap<String, ActorProfileInfo>()

private fun fetchWikiSummary(lang: String, actorName: String): ActorProfileInfo? {
    var conn: HttpURLConnection? = null
    return try {
        val encoded = URLEncoder.encode(actorName.trim().replace(' ', '_'), "UTF-8")
        val url = "https://$lang.wikipedia.org/api/rest_v1/page/summary/$encoded"
        conn = openHttpConnection(
            url,
            connectTimeoutMs = 6000,
            readTimeoutMs = 6000,
            headers = mapOf("User-Agent" to "SimpleIPTV/1.0 (Android)")
        )
        if (conn.responseCode !in 200..299) return null
        val text = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val json = JSONObject(text)
        val type = json.optString("type", "")
        if (type == "disambiguation") return null
        val thumb = json.optJSONObject("thumbnail")?.optString("source", "")
            ?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
        val extract = json.optString("extract", "")
            .trim()
            .takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
        if (thumb == null && extract == null) null else ActorProfileInfo(photoUrl = thumb, bio = extract)
    } catch (_: Exception) {
        null
    } finally {
        try { conn?.disconnect() } catch (_: Exception) {}
    }
}

private fun fetchWikiSearchProfile(lang: String, actorName: String): ActorProfileInfo? {
    var conn: HttpURLConnection? = null
    return try {
        val encoded = URLEncoder.encode(actorName.trim(), "UTF-8")
        val url = "https://$lang.wikipedia.org/w/api.php?action=query&generator=search&gsrsearch=$encoded&gsrlimit=1&prop=pageimages|extracts&exintro=1&explaintext=1&piprop=thumbnail&pithumbsize=240&format=json"
        conn = openHttpConnection(
            url,
            connectTimeoutMs = 6000,
            readTimeoutMs = 6000,
            headers = mapOf("User-Agent" to "SimpleIPTV/1.0 (Android)")
        )
        if (conn.responseCode !in 200..299) return null
        val text = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val json = JSONObject(text)
        val pages = json.optJSONObject("query")?.optJSONObject("pages") ?: return null
        val keys = pages.keys()
        if (!keys.hasNext()) return null
        val page = pages.optJSONObject(keys.next()) ?: return null
        val thumb = page.optJSONObject("thumbnail")?.optString("source", "")
            ?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
        val extract = page.optString("extract", "")
            .trim()
            .takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
        if (thumb == null && extract == null) null else ActorProfileInfo(photoUrl = thumb, bio = extract)
    } catch (_: Exception) {
        null
    } finally {
        try { conn?.disconnect() } catch (_: Exception) {}
    }
}

suspend fun fetchActorProfile(actorName: String): ActorProfileInfo = withContext(Dispatchers.IO) {
    val trimmed = actorName.trim()
    if (trimmed.isEmpty()) return@withContext ActorProfileInfo()
    val cacheKey = trimmed.lowercase(Locale.US)
    actorProfileCache[cacheKey]?.let { return@withContext it }

    val enSummary = fetchWikiSummary("en", trimmed)
    if (enSummary?.photoUrl != null) {
        actorProfileCache[cacheKey] = enSummary
        return@withContext enSummary
    }
    val trSummary = fetchWikiSummary("tr", trimmed)
    if (trSummary?.photoUrl != null) {
        val merged = ActorProfileInfo(photoUrl = trSummary.photoUrl, bio = enSummary?.bio ?: trSummary.bio)
        actorProfileCache[cacheKey] = merged
        return@withContext merged
    }
    val enSearch = fetchWikiSearchProfile("en", trimmed)
    if (enSearch?.photoUrl != null) {
        actorProfileCache[cacheKey] = enSearch
        return@withContext enSearch
    }
    val trSearch = fetchWikiSearchProfile("tr", trimmed)
    val best = ActorProfileInfo(
        photoUrl = trSearch?.photoUrl,
        bio = enSummary?.bio ?: trSummary?.bio ?: enSearch?.bio ?: trSearch?.bio
    )
    actorProfileCache[cacheKey] = best
    best
}

fun formatPrettyDuration(rawDuration: String, durationSecs: Long = 0L): String {
    fun fromSeconds(totalSecs: Long): String {
        if (totalSecs <= 0L) return ""
        val h = totalSecs / 3600L
        val m = (totalSecs % 3600L) / 60L
        val s = totalSecs % 60L
        return when {
            h > 0L && m > 0L -> "${h}h ${m}m"
            h > 0L -> "${h}h"
            m > 0L -> "${m}m"
            s > 0L -> "${s}s"
            else -> ""
        }
    }

    if (durationSecs > 0L) {
        return fromSeconds(durationSecs)
    }

    val trimmed = rawDuration.trim()
    if (trimmed.isEmpty() || trimmed == "0" || trimmed.equals("null", ignoreCase = true)) return ""
    if (trimmed == "00:00:00" || trimmed == "0:00:00" || trimmed == "00:00") return ""

    if (trimmed.contains(":")) {
        val parts = trimmed.split(":").mapNotNull { it.trim().toLongOrNull() }
        val totalSecs = when (parts.size) {
            3 -> parts[0] * 3600L + parts[1] * 60L + parts[2]
            2 -> parts[0] * 60L + parts[1]
            else -> 0L
        }
        return fromSeconds(totalSecs)
    }

    val numeric = trimmed.toLongOrNull()
    if (numeric != null && numeric > 0L) {
        // Xtream sometimes provides minutes (e.g. 113) or seconds (e.g. 6780)
        return if (numeric > 500L) fromSeconds(numeric) else fromSeconds(numeric * 60L)
    }
    return trimmed
}

fun extractReleaseYear(releaseDate: String): String {
    val trimmed = releaseDate.trim()
    if (trimmed.isEmpty() || trimmed.equals("null", ignoreCase = true)) return ""
    val match = Regex("\\b(19|20)\\d{2}\\b").find(trimmed)
    return match?.value ?: trimmed
}

fun buildYoutubeTrailerUrl(raw: String): String? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty() || trimmed.equals("null", ignoreCase = true) || trimmed == "0") return null
    return if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
        trimmed
    } else {
        "https://www.youtube.com/watch?v=$trimmed"
    }
}

// --- UNIVERSAL CLOCK & BATTERY HELPERS ---

@Composable
fun rememberUniversalClock(): String {
    var timeText by remember { mutableStateOf(formatUniversalDateTime(System.currentTimeMillis())) }
    LaunchedEffect(Unit) {
        while (true) {
            timeText = formatUniversalDateTime(System.currentTimeMillis())
            delay(5.seconds)
        }
    }
    return timeText
}

@Composable
fun rememberBatteryPercentage(): Int {
    val context = LocalContext.current
    var batteryPct by remember {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val initial = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
        mutableIntStateOf(initial.coerceIn(0, 100))
    }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_BATTERY_CHANGED) {
                    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                    if (level >= 0 && scale > 0) {
                        batteryPct = ((level * 100f) / scale).toInt().coerceIn(0, 100)
                    }
                }
            }
        }
        val sticky = ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        if (sticky != null) {
            val level = sticky.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = sticky.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            if (level >= 0 && scale > 0) {
                batteryPct = ((level * 100f) / scale).toInt().coerceIn(0, 100)
            }
        }
        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {
            }
        }
    }
    return batteryPct
}
