@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
package com.micka.simpleiptv

import android.content.Context
import android.os.Bundle
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.core.content.edit
import org.json.JSONObject
import org.json.JSONArray
import android.widget.Toast
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL
import java.util.UUID
import androidx.activity.compose.BackHandler
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import java.util.*
import androidx.compose.ui.text.style.TextOverflow
import android.util.Log
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import java.io.Serializable
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import android.content.res.Configuration
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.material.icons.filled.Menu
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import coil.compose.SubcomposeAsyncImage
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import android.app.PictureInPictureParams
import android.util.Rational
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.mutableStateOf
import androidx.core.net.toUri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.ui.draw.rotate
import android.media.AudioManager
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.media3.ui.TrackSelectionDialogBuilder
import androidx.media3.common.C
import androidx.compose.material.icons.filled.Fullscreen
import android.content.BroadcastReceiver
import android.content.Intent
import android.content.IntentFilter
import android.app.PendingIntent
import android.app.RemoteAction
import android.graphics.drawable.Icon
import androidx.media3.common.Player
import androidx.core.content.ContextCompat
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.compose.material.icons.filled.AspectRatio
import android.util.Base64
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Close
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.FiberManualRecord
import android.net.Uri
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.draw.alpha
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material.icons.filled.VerticalAlignBottom
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.ui.input.pointer.PointerEventPass

// --- DATA MODELS ---

data class Playlist(
    val id: String, val name: String, val type: String, val url: String, val username: String = "", val password: String = ""
)

data class Channel(
    val name: String,
    val streamUrl: String,
    val category: String = "OTHER",
    val logoUrl: String? = null,
    val number: String = "",
    val id: String = name
) : Serializable

fun clearPlaylistCache(context: Context, playlistId: String) {
    try {
        listOf(
            "${playlistId}_parsed.dat",
            "${playlistId}_vod.dat",
            "${playlistId}_series.dat",
            "${playlistId}_info.json"
        ).forEach { name ->
            val f = File(context.filesDir, name)
            if (f.exists()) f.delete()
        }
        context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE).edit {
            remove("LAST_PARSE_$playlistId")
            remove("LAST_VOD_PARSE_$playlistId")
            remove("LAST_SERIES_PARSE_$playlistId")
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }
}

@Suppress("SpellCheckingInspection")
fun isUncategorized(category: String): Boolean {
    val trimmed = category.trim().lowercase()
    return trimmed.isEmpty() ||
           trimmed == "other" ||
           trimmed == "others" ||
           trimmed == "uncategorized" ||
           trimmed == "uncategorised" ||
           trimmed == "unknown" ||
           trimmed == "sans categorie" ||
           trimmed == "sans catégorie" ||
           trimmed == "sin categoria" ||
           trimmed == "sin categoría"
}

data class EpgProgram(
    val title: String,
    val start: String,
    val end: String,
    val description: String
)

// --- LOCAL STORAGE & PREFERENCES ---

fun savePlaylists(context: Context, playlists: List<Playlist>) {
    val prefs = context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE)
    val stringData = playlists.joinToString("|||") { "${it.id}::${it.name}::${it.type}::${it.url}::${it.username}::${it.password}" }
    prefs.edit { putString("PLAYLIST_DATA", stringData) }
}

fun loadPlaylists(context: Context): List<Playlist> {
    val prefs = context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE)
    val stringData = prefs.getString("PLAYLIST_DATA", "") ?: ""
    if (stringData.isEmpty()) return emptyList()
    return try {
        stringData.split("|||").map {
            val p = it.split("::")
            Playlist(p[0], p[1], p[2], p[3], p.getOrElse(4) { "" }, p.getOrElse(5) { "" })
        }
    } catch (e: Exception) {
        e.printStackTrace()
        emptyList()
    }
}

fun setLastOpenedPlaylistId(context: Context, id: String?) {
    context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE).edit {
        putString("LAST_OPENED_ID", id)
    }
}

fun getLastOpenedPlaylistId(context: Context): String? {
    return context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE).getString("LAST_OPENED_ID", null)
}

fun saveLastSelection(context: Context, playlistId: String, category: String, channelId: String?) {
    val prefs = context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE)
    prefs.edit {
        putString("LAST_CAT_$playlistId", category)
            .putString("LAST_CHAN_$playlistId", channelId)
    }
}

fun getLastCategory(context: Context, playlistId: String): String =
    context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE).getString("LAST_CAT_$playlistId", "ALL") ?: "ALL"

fun getLastChannelId(context: Context, playlistId: String): String? =
    context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE).getString("LAST_CHAN_$playlistId", null)

fun saveFavorites(context: Context, playlistId: String, favorites: List<String>) {
    val prefs = context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE)
    prefs.edit { putString("FAVS_LIST_$playlistId", favorites.joinToString("|||")) }
}

fun loadFavorites(context: Context, playlistId: String): List<String> {
    val prefs = context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE)
    val str = prefs.getString("FAVS_LIST_$playlistId", null)
    if (str != null) return if (str.isEmpty()) emptyList() else str.split("|||")

    // Migrate legacy favorites format if necessary
    val oldSet = prefs.getStringSet("FAVS_$playlistId", emptySet()) ?: emptySet()
    return oldSet.toList()
}

fun getSavedResizeMode(context: Context): Int {
    return context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE)
        .getInt("RESIZE_MODE", AspectRatioFrameLayout.RESIZE_MODE_FIT)
}

fun saveResizeMode(context: Context, mode: Int) {
    context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE)
        .edit { putInt("RESIZE_MODE", mode) }
}

fun getCustomCategoryOrder(context: Context, playlistId: String): List<String> {
    val prefs = context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE)
    val key = "CUSTOM_CAT_ORDER_$playlistId"
    val str = if (prefs.contains(key)) {
        prefs.getString(key, "") ?: ""
    } else {
        val global = prefs.getString("CUSTOM_CAT_ORDER", "") ?: ""
        prefs.edit { putString(key, global) }
        global
    }
    return if (str.isEmpty()) emptyList() else str.split("|||")
}

fun saveCustomCategoryOrder(context: Context, playlistId: String, order: List<String>) {
    context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE).edit {
        putString("CUSTOM_CAT_ORDER_$playlistId", order.joinToString("|||"))
    }
}

fun getSetting(context: Context, key: String, default: String): String {
    return context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE).getString(key, default) ?: default
}

fun saveSetting(context: Context, key: String, value: String) {
    context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE).edit { putString(key, value) }
}

fun getPlaylistSetting(context: Context, playlistId: String, key: String, default: String): String {
    val prefs = context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE)
    val playlistKey = "${key}_$playlistId"
    if (prefs.contains(playlistKey)) {
        return prefs.getString(playlistKey, default) ?: default
    } else {
        val globalVal = prefs.getString(key, default) ?: default
        prefs.edit { putString(playlistKey, globalVal) }
        return globalVal
    }
}

fun savePlaylistSetting(context: Context, playlistId: String, key: String, value: String) {
    context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE).edit { putString("${key}_$playlistId", value) }
}

fun getHiddenCategories(context: Context, playlistId: String): Set<String> {
    val prefs = context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE)
    val key = "HIDDEN_CATS_$playlistId"
    if (prefs.contains(key)) {
        return prefs.getStringSet(key, emptySet()) ?: emptySet()
    } else {
        val global = prefs.getStringSet("HIDDEN_CATS", emptySet()) ?: emptySet()
        prefs.edit { putStringSet(key, global) }
        return global
    }
}

fun saveHiddenCategories(context: Context, playlistId: String, hidden: Set<String>) {
    context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE).edit {
        putStringSet("HIDDEN_CATS_$playlistId", hidden)
    }
}

fun getUpdateInterval(context: Context, playlistId: String): Long {
    val prefs = context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE)
    val key = "UPDATE_INTERVAL_$playlistId"
    if (prefs.contains(key)) {
        return prefs.getLong(key, 86400000L)
    } else {
        val global = prefs.getLong("UPDATE_INTERVAL", 86400000L)
        prefs.edit { putLong(key, global) }
        return global
    }
}

fun saveUpdateInterval(context: Context, playlistId: String, ms: Long) {
    context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE).edit {
        putLong("UPDATE_INTERVAL_$playlistId", ms)
    }
}

// --- PARSERS & FETCHERS ---

fun parseM3U(m3uData: String): List<Channel> {
    val channels = mutableListOf<Channel>()
    val lines = m3uData.lines()

    var currentCategory = "OTHER"
    var currentLogo: String? = null
    var currentName = "Unknown Channel"
    var currentOfficialChno: String? = null
    var hasExplicitGroup = false

    var globalChannelCounter = 1
    val separatorRegex = Regex("""^[*=\-~|>]+(.*?)[*=\-~|<]+$""")

    for (line in lines) {
        val trimmedLine = line.trim()
        if (trimmedLine.isEmpty()) continue

        if (trimmedLine.startsWith("#EXTGRP:")) {
            currentCategory = trimmedLine.substringAfter(":", "OTHER").trim()
        }
        else if (trimmedLine.startsWith("#EXTINF")) {
            hasExplicitGroup = false

            val groupMatch = Regex("""(?:group-title|tvg-group)="([^"]*)"""").find(trimmedLine)
            if (groupMatch != null && groupMatch.groupValues[1].isNotBlank()) {
                currentCategory = groupMatch.groupValues[1].trim()
                hasExplicitGroup = true
            }

            val logoMatch = Regex("""tvg-logo="([^"]*)"""").find(trimmedLine)
            currentLogo = logoMatch?.groupValues?.get(1)

            val chnoMatch = Regex("""tvg-chno="([^"]*)"""").find(trimmedLine)
            currentOfficialChno = chnoMatch?.groupValues?.get(1)

            currentName = trimmedLine.substringAfterLast(",", "Unknown Channel").trim()
        }
        else if (trimmedLine.startsWith("http")) {
            val separatorMatch = separatorRegex.find(currentName)

            if (separatorMatch != null && separatorMatch.groupValues[1].isNotBlank()) {
                if (!hasExplicitGroup) {
                    currentCategory = separatorMatch.groupValues[1].trim()
                }
            }

            val finalNumber = currentOfficialChno?.takeIf { it.isNotBlank() } ?: globalChannelCounter.toString()

            channels.add(Channel(currentName, trimmedLine, currentCategory, currentLogo, finalNumber))
            globalChannelCounter++

            // Reset state for next channel iteration
            currentLogo = null
            currentName = "Unknown Channel"
            currentOfficialChno = null
            hasExplicitGroup = false
        }
    }
    return channels
}

fun parseXtreamJson(categoriesJson: String, streamsJson: String, baseUrl: String, user: String, pass: String): List<Channel> {
    try {
        val categoriesArray = JSONArray(categoriesJson)
        val categoryMap = mutableMapOf<String, String>()
        val categoryOrder = mutableListOf<String>()

        for (i in 0 until categoriesArray.length()) {
            val catObj = categoriesArray.getJSONObject(i)
            val id = catObj.optString("category_id")
            val name = catObj.optString("category_name", "OTHER").trim()

            categoryMap[id] = name
            if (!categoryOrder.contains(name)) {
                categoryOrder.add(name)
            }
        }

        val tempChannels = mutableListOf<Channel>()
        val streamsArray = JSONArray(streamsJson)

        for (i in 0 until streamsArray.length()) {
            val streamObj = streamsArray.getJSONObject(i)

            val name = streamObj.optString("name", "Unknown Channel").trim()
            val streamId = streamObj.optString("stream_id")
            val categoryId = streamObj.optString("category_id")
            val logo = streamObj.optString("stream_icon").takeIf { it.isNotBlank() }

            val jsonNum = streamObj.optString("num")
            val channelNumber = jsonNum.takeIf { it.isNotBlank() && it != "0" } ?: (i + 1).toString()

            val categoryName = categoryMap[categoryId] ?: "OTHER"
            val streamUrl = "$baseUrl/$user/$pass/$streamId"

            tempChannels.add(Channel(name, streamUrl, categoryName, logo, channelNumber))
        }

        return tempChannels.sortedBy { channel ->
            val index = categoryOrder.indexOf(channel.category)
            if (index == -1) Int.MAX_VALUE else index
        }

    } catch (e: Exception) {
        Log.e("IPTV_ERROR", "Failed to parse JSON", e)
        return emptyList()
    }
}

fun attemptXtreamExtraction(name: String, m3uUrl: String, existingId: String? = null): Playlist? {
    return try {
        val uri = m3uUrl.toUri()
        val username = uri.getQueryParameter("username")
        val password = uri.getQueryParameter("password")

        if (!username.isNullOrBlank() && !password.isNullOrBlank()) {
            val baseUrl = "${uri.scheme}://${uri.authority}"
            Playlist(
                id = existingId ?: UUID.randomUUID().toString(),
                name = name,
                type = "XTREAM",
                url = baseUrl,
                username = username,
                password = password
            )
        } else {
            null
        }
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

suspend fun fetchXtreamEpg(playlist: Playlist?, channel: Channel?): List<EpgProgram> {
    if (playlist == null || playlist.type != "XTREAM" || channel == null) return emptyList()

    return try {
        withContext(Dispatchers.IO) {
            val streamId = channel.streamUrl.substringAfterLast("/")
            val baseUrl = if (playlist.url.endsWith("/")) playlist.url.dropLast(1) else playlist.url

            val apiUrl = "$baseUrl/player_api.php?username=${playlist.username}&password=${playlist.password}&action=get_short_epg&stream_id=$streamId"

            val response = URL(apiUrl).readText()
            val json = JSONObject(response)
            val listings = json.optJSONArray("epg_listings") ?: return@withContext emptyList()

            val programs = mutableListOf<EpgProgram>()
            for (i in 0 until listings.length()) {
                val item = listings.getJSONObject(i)

                val rawTitle = item.optString("title", "")
                val rawDesc = item.optString("description", "")

                val title = try { String(Base64.decode(rawTitle, Base64.DEFAULT)) } catch(_: Exception){ rawTitle }
                val desc = try { String(Base64.decode(rawDesc, Base64.DEFAULT)) } catch(_: Exception){ rawDesc }

                val start = item.optString("start", "").substringAfter(" ").take(5)
                val end = item.optString("end", "").substringAfter(" ").take(5)

                programs.add(EpgProgram(
                    title = title.ifBlank { rawTitle },
                    start = start,
                    end = end,
                    description = desc.ifBlank { rawDesc }
                ))
            }
            programs
        }
    } catch (e: Exception) {
        e.printStackTrace()
        emptyList()
    }
}

// --- MAIN ACTIVITY ---

var isAppInPipMode = mutableStateOf(false)
var globalPlayer: ExoPlayer? = null

class MainActivity : ComponentActivity() {

    private val actionPipPlayPause = "pip_play_pause"

    private val pipReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == actionPipPlayPause) {
                globalPlayer?.let { player ->
                    if (player.isPlaying) player.pause() else player.play()
                    updatePipParams()
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Keep screen awake while app is running
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        MediaTransferManager.init(applicationContext)

        ContextCompat.registerReceiver(
            this,
            pipReceiver,
            IntentFilter(actionPipPlayPause),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        WindowCompat.setDecorFitsSystemWindows(window, false)
        val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)

        windowInsetsController.hide(WindowInsetsCompat.Type.systemBars())
        windowInsetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        setContent {
            MaterialTheme(colorScheme = darkColorScheme(background = Color(0xFF0F172A))) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AppNavigation()
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) {
            MediaTransferManager.stopAllRecordings()
        }
        try { unregisterReceiver(pipReceiver) } catch (e: Exception) { e.printStackTrace() }
    }

    private fun getPipParams(): PictureInPictureParams? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val isPlaying = globalPlayer?.isPlaying == true

            val iconRes = if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
            val icon = Icon.createWithResource(this, iconRes)

            val intent = Intent(actionPipPlayPause).setPackage(packageName)
            val pendingIntent = PendingIntent.getBroadcast(
                this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val action = RemoteAction(icon, if (isPlaying) "Pause" else "Play", "Play/Pause", pendingIntent)

            return PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .setActions(listOf(action))
                .build()
        }
        return null
    }

    private fun updatePipParams() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getPipParams()?.let { setPictureInPictureParams(it) }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (globalPlayer?.isPlaying == true) {
                getPipParams()?.let { enterPictureInPictureMode(it) }
            }
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isAppInPipMode.value = isInPictureInPictureMode
    }
}

// --- NAVIGATION MANAGER ---

private sealed interface DetailRoute {
    data class Movie(val item: VodItem) : DetailRoute
    data class Series(val item: SeriesItem) : DetailRoute
    data class Actor(
        val name: String,
        val sourceMovie: VodItem? = null,
        val sourceSeries: SeriesItem? = null
    ) : DetailRoute
}

@Composable
fun AppNavigation() {
    val context = LocalContext.current
    val playlists = remember { loadPlaylists(context) }

    val sharedPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = true
            globalPlayer = this
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            sharedPlayer.release()
            globalPlayer = null
        }
    }

    var activePlaylist by remember {
        mutableStateOf(getLastOpenedPlaylistId(context)?.let { id -> playlists.find { it.id == id } })
    }
    var currentScreen by remember {
        mutableStateOf(if (activePlaylist != null) "LOADING" else "DASHBOARD")
    }

    var activeChannels by remember { mutableStateOf<List<Channel>>(emptyList()) }
    var selectedChannel by remember { mutableStateOf<Channel?>(null) }
    var currentPlaybackQueue by remember { mutableStateOf<List<Channel>>(emptyList()) }

    var activePlaylistTab by remember { mutableStateOf("LIVE") }
    var activeAccountInfo by remember { mutableStateOf<PlaylistAccountInfo?>(null) }
    var isAccountInfoLoading by remember { mutableStateOf(false) }

    var activeMovies by remember { mutableStateOf<List<VodItem>>(emptyList()) }
    var moviesLoading by remember { mutableStateOf(false) }
    var moviesError by remember { mutableStateOf<String?>(null) }
    var moviesLoadedPlaylistId by remember { mutableStateOf<String?>(null) }

    var activeSeries by remember { mutableStateOf<List<SeriesItem>>(emptyList()) }
    var seriesLoading by remember { mutableStateOf(false) }
    var seriesError by remember { mutableStateOf<String?>(null) }
    var seriesLoadedPlaylistId by remember { mutableStateOf<String?>(null) }

    var vodPlaybackRequest by remember { mutableStateOf<VodPlaybackRequest?>(null) }
    var detailStack by remember { mutableStateOf<List<DetailRoute>>(emptyList()) }
    var moviesRetryTrigger by remember { mutableIntStateOf(0) }
    var seriesRetryTrigger by remember { mutableIntStateOf(0) }

    var moviesGridState by remember { mutableStateOf(LazyGridState()) }
    var moviesSelectedCategory by remember { mutableStateOf("ALL") }
    var moviesSearchQuery by remember { mutableStateOf("") }
    var moviesSortMode by remember { mutableStateOf("DEFAULT") }

    var seriesGridState by remember { mutableStateOf(LazyGridState()) }
    var seriesSelectedCategory by remember { mutableStateOf("ALL") }
    var seriesSearchQuery by remember { mutableStateOf("") }
    var seriesSortMode by remember { mutableStateOf("DEFAULT") }

    fun pushDetail(route: DetailRoute) {
        detailStack = detailStack + route
        currentScreen = when (route) {
            is DetailRoute.Movie -> "MOVIE_DETAIL"
            is DetailRoute.Series -> "SERIES_DETAIL"
            is DetailRoute.Actor -> "ACTOR_DETAIL"
        }
    }

    fun popDetail() {
        val updated = if (detailStack.isNotEmpty()) detailStack.dropLast(1) else emptyList()
        detailStack = updated
        val top = updated.lastOrNull()
        currentScreen = when (top) {
            is DetailRoute.Movie -> "MOVIE_DETAIL"
            is DetailRoute.Series -> "SERIES_DETAIL"
            is DetailRoute.Actor -> "ACTOR_DETAIL"
            null -> "CHANNELS"
        }
    }

    // Fetch playlist account info whenever active playlist changes
    LaunchedEffect(activePlaylist?.id) {
        val pl = activePlaylist
        if (pl == null) {
            activeAccountInfo = null
            isAccountInfoLoading = false
        } else {
            if (moviesLoadedPlaylistId != pl.id) {
                activeMovies = emptyList()
                moviesError = null
                moviesLoadedPlaylistId = null
                moviesGridState = LazyGridState()
                moviesSelectedCategory = "ALL"
                moviesSearchQuery = ""
                moviesSortMode = "DEFAULT"
            }
            if (seriesLoadedPlaylistId != pl.id) {
                activeSeries = emptyList()
                seriesError = null
                seriesLoadedPlaylistId = null
                seriesGridState = LazyGridState()
                seriesSelectedCategory = "ALL"
                seriesSearchQuery = ""
                seriesSortMode = "DEFAULT"
            }
            isAccountInfoLoading = true
            activeAccountInfo = fetchPlaylistAccountInfo(context, pl)
            isAccountInfoLoading = false
        }
    }

    // Lazily fetch Movies when Movies tab is opened
    LaunchedEffect(activePlaylist?.id, activePlaylistTab, moviesRetryTrigger) {
        val pl = activePlaylist ?: return@LaunchedEffect
        if (activePlaylistTab == "MOVIES" && moviesLoadedPlaylistId != pl.id && !moviesLoading) {
            moviesLoading = true
            moviesError = null
            try {
                val result = loadOrFetchVodMovies(context, pl, activeChannels, forceRefresh = moviesRetryTrigger > 0)
                activeMovies = result
                moviesLoadedPlaylistId = pl.id
            } catch (e: Exception) {
                Log.e("IPTV_ERROR", "Failed loading movies", e)
                moviesError = "Failed to load movies: ${e.message ?: "Network error"}"
            } finally {
                moviesLoading = false
            }
        }
    }

    // Lazily fetch Series when Series tab or Actor detail screen is opened
    LaunchedEffect(activePlaylist?.id, activePlaylistTab, currentScreen, seriesRetryTrigger) {
        val pl = activePlaylist ?: return@LaunchedEffect
        val needsSeries = activePlaylistTab == "SERIES" || currentScreen == "ACTOR_DETAIL"
        if (needsSeries && seriesLoadedPlaylistId != pl.id && !seriesLoading) {
            seriesLoading = true
            seriesError = null
            try {
                val result = loadOrFetchSeries(context, pl, forceRefresh = seriesRetryTrigger > 0)
                activeSeries = result
                seriesLoadedPlaylistId = pl.id
            } catch (e: Exception) {
                Log.e("IPTV_ERROR", "Failed loading series", e)
                seriesError = "Failed to load series: ${e.message ?: "Network error"}"
            } finally {
                seriesLoading = false
            }
        }
    }

    fun exitToDashboard() {
        sharedPlayer.stop()
        setLastOpenedPlaylistId(context, null)
        activePlaylistTab = "LIVE"
        activeChannels = emptyList()
        activeMovies = emptyList()
        activeSeries = emptyList()
        activeAccountInfo = null
        detailStack = emptyList()
        moviesGridState = LazyGridState()
        moviesSelectedCategory = "ALL"
        moviesSearchQuery = ""
        moviesSortMode = "DEFAULT"
        seriesGridState = LazyGridState()
        seriesSelectedCategory = "ALL"
        seriesSearchQuery = ""
        seriesSortMode = "DEFAULT"
        moviesLoadedPlaylistId = null
        seriesLoadedPlaylistId = null
        moviesRetryTrigger = 0
        seriesRetryTrigger = 0
        activePlaylist = null
        currentScreen = "DASHBOARD"
    }

    val navTransfers by MediaTransferManager.activeTransfers.collectAsState()
    val activeNavRec = navTransfers.values.firstOrNull { it.isRecording }
    var pendingNavAction by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    fun runOrConfirmWhileRecording(actionText: String, action: () -> Unit) {
        if (activeNavRec != null) {
            pendingNavAction = actionText to action
        } else {
            action()
        }
    }

    fun switchPlaylistTab(tab: String) {
        if (tab != activePlaylistTab) {
            runOrConfirmWhileRecording("switch tab") {
                if (activePlaylistTab == "LIVE") {
                    sharedPlayer.stop()
                }
                activePlaylistTab = tab
            }
        }
    }

    val hideAdultContent = getSetting(context, "HIDE_ADULT_CONTENT", "true").toBoolean()

    val safeChannels = remember(activeChannels, hideAdultContent) {
        if (hideAdultContent) {
            activeChannels.filter { channel -> !isAdultContent(channel.category, channel.name) }
        } else {
            activeChannels
        }
    }

    when (currentScreen) {
        "DASHBOARD" -> {
            DashboardScreen(
                onPlaylistClicked = { playlist ->
                    activePlaylist = playlist
                    activePlaylistTab = "LIVE"
                    setLastOpenedPlaylistId(context, playlist.id)
                    currentScreen = "LOADING"
                },
                onSettingsClick = {
                    currentScreen = "DASHBOARD_SETTINGS"
                },
                onOfflineLibraryClick = {
                    currentScreen = "OFFLINE_LIBRARY"
                }
            )
        }
        "DASHBOARD_SETTINGS" -> {
            DashboardSettingsScreen(
                onBack = { currentScreen = "DASHBOARD" }
            )
        }
        "OFFLINE_LIBRARY" -> {
            OfflineLibraryScreen(
                onBack = { currentScreen = "DASHBOARD" },
                onPlayOffline = { req ->
                    vodPlaybackRequest = req.copy(returnScreen = "OFFLINE_LIBRARY")
                    currentScreen = "VOD_PLAYER"
                }
            )
        }
        "PLAYLIST_LIBRARY" -> {
            OfflineLibraryScreen(
                playlistIdFilter = activePlaylist?.id,
                onBack = { currentScreen = "CHANNELS" },
                onPlayOffline = { req ->
                    vodPlaybackRequest = req.copy(returnScreen = "PLAYLIST_LIBRARY")
                    currentScreen = "VOD_PLAYER"
                }
            )
        }
        "LOADING" -> {
            LoadingScreen(
                playlist = activePlaylist!!,
                onLoaded = { channels ->
                    activeChannels = channels
                    activePlaylistTab = "LIVE"
                    currentScreen = "CHANNELS"
                },
                onError = {
                    setLastOpenedPlaylistId(context, null)
                    currentScreen = "DASHBOARD"
                },
                onBackToPlaylists = ::exitToDashboard
            )
        }
        "CHANNELS" -> {
            val pl = activePlaylist
            when (activePlaylistTab) {
                "MOVIES" -> {
                    if (pl != null) {
                        MoviesScreen(
                            playlist = pl,
                            movies = activeMovies,
                            isLoading = moviesLoading,
                            errorMessage = moviesError,
                            hideAdultContent = hideAdultContent,
                            onTabSelected = ::switchPlaylistTab,
                            onBackToPlaylists = { runOrConfirmWhileRecording("return to playlists") { exitToDashboard() } },
                            onSettingsClick = {
                                runOrConfirmWhileRecording("open settings") {
                                    sharedPlayer.stop()
                                    currentScreen = "SETTINGS"
                                }
                            },
                            onExitApp = {
                                runOrConfirmWhileRecording("exit the app") {
                                    sharedPlayer.stop()
                                    sharedPlayer.release()
                                    (context as? android.app.Activity)?.finish()
                                }
                            },
                            onDownloadsClick = {
                                runOrConfirmWhileRecording("open downloads") {
                                    sharedPlayer.stop()
                                    currentScreen = "PLAYLIST_LIBRARY"
                                }
                            },
                            onMovieClick = { movie ->
                                pushDetail(DetailRoute.Movie(movie))
                            },
                            onRetry = {
                                moviesLoadedPlaylistId = null
                                moviesRetryTrigger++
                            },
                            gridState = moviesGridState,
                            selectedCategory = moviesSelectedCategory,
                            onSelectedCategoryChange = { cat ->
                                if (cat != moviesSelectedCategory) {
                                    moviesSelectedCategory = cat
                                    moviesGridState = LazyGridState()
                                }
                            },
                            movieSearchQuery = moviesSearchQuery,
                            onMovieSearchQueryChange = { q ->
                                if (q != moviesSearchQuery) {
                                    moviesSearchQuery = q
                                    moviesGridState = LazyGridState()
                                }
                            },
                            sortMode = moviesSortMode,
                            onSortModeChange = { moviesSortMode = it }
                        )
                    }
                }
                "SERIES" -> {
                    if (pl != null) {
                        SeriesScreen(
                            playlist = pl,
                            seriesList = activeSeries,
                            isLoading = seriesLoading,
                            errorMessage = seriesError,
                            hideAdultContent = hideAdultContent,
                            onTabSelected = ::switchPlaylistTab,
                            onBackToPlaylists = { runOrConfirmWhileRecording("return to playlists") { exitToDashboard() } },
                            onSettingsClick = {
                                runOrConfirmWhileRecording("open settings") {
                                    sharedPlayer.stop()
                                    currentScreen = "SETTINGS"
                                }
                            },
                            onExitApp = {
                                runOrConfirmWhileRecording("exit the app") {
                                    sharedPlayer.stop()
                                    sharedPlayer.release()
                                    (context as? android.app.Activity)?.finish()
                                }
                            },
                            onDownloadsClick = {
                                runOrConfirmWhileRecording("open downloads") {
                                    sharedPlayer.stop()
                                    currentScreen = "PLAYLIST_LIBRARY"
                                }
                            },
                            onSeriesClick = { series ->
                                pushDetail(DetailRoute.Series(series))
                            },
                            onRetry = {
                                seriesLoadedPlaylistId = null
                                seriesRetryTrigger++
                            },
                            gridState = seriesGridState,
                            selectedCategory = seriesSelectedCategory,
                            onSelectedCategoryChange = { cat ->
                                if (cat != seriesSelectedCategory) {
                                    seriesSelectedCategory = cat
                                    seriesGridState = LazyGridState()
                                }
                            },
                            seriesSearchQuery = seriesSearchQuery,
                            onSeriesSearchQueryChange = { q ->
                                if (q != seriesSearchQuery) {
                                    seriesSearchQuery = q
                                    seriesGridState = LazyGridState()
                                }
                            },
                            sortMode = seriesSortMode,
                            onSortModeChange = { seriesSortMode = it }
                        )
                    }
                }
                else -> {
                    ChannelListScreen(
                        playlistId = pl?.id ?: "default",
                        channels = safeChannels,
                        sharedPlayer = sharedPlayer,
                        onChannelClick = { channel, queue ->
                            selectedChannel = channel
                            currentPlaybackQueue = queue
                            currentScreen = "PLAYER"
                        },
                        onBack = {
                            runOrConfirmWhileRecording("exit the app") {
                                sharedPlayer.stop()
                                sharedPlayer.release()
                                (context as? android.app.Activity)?.finish()
                            }
                        },
                        onBackToPlaylists = { runOrConfirmWhileRecording("return to playlists") { exitToDashboard() } },
                        onTabSelected = ::switchPlaylistTab,
                        onSettingsClick = {
                            runOrConfirmWhileRecording("open settings") {
                                sharedPlayer.stop()
                                currentScreen = "SETTINGS"
                            }
                        },
                        onDownloadsClick = {
                            runOrConfirmWhileRecording("open downloads") {
                                sharedPlayer.stop()
                                currentScreen = "PLAYLIST_LIBRARY"
                            }
                        },
                        onPlayRecording = { req ->
                            sharedPlayer.stop()
                            vodPlaybackRequest = req.copy(returnScreen = "CHANNELS")
                            currentScreen = "VOD_PLAYER"
                        }
                    )
                }
            }
        }
        "PLAYER" -> {
            val pId = activePlaylist?.id ?: ""
            val isFav = loadFavorites(context, pId).let { favs ->
                favs.contains(selectedChannel?.id) || favs.contains(selectedChannel?.name)
            }
            val playerTransfers by MediaTransferManager.activeTransfers.collectAsState()
            val activePlayerRec = playerTransfers.values.firstOrNull { it.isRecording }
            var pendingPlayerSwitch by remember { mutableStateOf<Channel?>(null) }

            fun switchPlayerChannel(target: Channel) {
                selectedChannel = target
                saveLastSelection(context, pId, getLastCategory(context, pId), target.id)
            }

            VideoPlayerScreen(
                playlistId = pId,
                sharedPlayer = sharedPlayer,
                currentChannel = selectedChannel,
                isFavorite = isFav,
                onToggleFavorite = {
                    selectedChannel?.let { ch ->
                        val currentFavs = loadFavorites(context, pId)
                        val isCurrent = currentFavs.contains(ch.id) || currentFavs.contains(ch.name)
                        val newFavs = if (isCurrent) currentFavs.filter { it != ch.id && it != ch.name } else currentFavs + ch.name
                        saveFavorites(context, pId, newFavs)
                    }
                },
                onNextChannel = {
                    val currentIndex = currentPlaybackQueue.indexOf(selectedChannel)
                    if (currentIndex != -1 && currentIndex < currentPlaybackQueue.size - 1) {
                        val nextChannel = currentPlaybackQueue[currentIndex + 1]
                        if (activePlayerRec != null && nextChannel.name != activePlayerRec.sourceKey) {
                            pendingPlayerSwitch = nextChannel
                        } else {
                            switchPlayerChannel(nextChannel)
                        }
                    }
                },
                onPrevChannel = {
                    val currentIndex = currentPlaybackQueue.indexOf(selectedChannel)
                    if (currentIndex > 0) {
                        val prevChannel = currentPlaybackQueue[currentIndex - 1]
                        if (activePlayerRec != null && prevChannel.name != activePlayerRec.sourceKey) {
                            pendingPlayerSwitch = prevChannel
                        } else {
                            switchPlayerChannel(prevChannel)
                        }
                    }
                },
                onBackClick = { currentScreen = "CHANNELS" }
            )

            pendingPlayerSwitch?.let { target ->
                StopRecordingConfirmDialog(
                    recordingTitle = activePlayerRec?.title ?: "current channel",
                    onCancel = { pendingPlayerSwitch = null },
                    onStopAndSwitch = {
                        activePlayerRec?.let { MediaTransferManager.stopRecording(it.sourceKey) }
                        switchPlayerChannel(target)
                        pendingPlayerSwitch = null
                    }
                )
            }
        }
        "MOVIE_DETAIL" -> {
            val pl = activePlaylist
            val movieRoute = detailStack.lastOrNull() as? DetailRoute.Movie
            if (pl != null && movieRoute != null) {
                MovieDetailScreen(
                    playlist = pl,
                    movie = movieRoute.item,
                    onBack = ::popDetail,
                    onPlayMovie = { req ->
                        vodPlaybackRequest = req.copy(returnScreen = "MOVIE_DETAIL")
                        currentScreen = "VOD_PLAYER"
                    },
                    onActorClick = { actorName ->
                        pushDetail(DetailRoute.Actor(name = actorName, sourceMovie = movieRoute.item))
                    }
                )
            } else {
                popDetail()
            }
        }
        "SERIES_DETAIL" -> {
            val pl = activePlaylist
            val seriesRoute = detailStack.lastOrNull() as? DetailRoute.Series
            if (pl != null && seriesRoute != null) {
                SeriesDetailScreen(
                    playlist = pl,
                    series = seriesRoute.item,
                    onBack = ::popDetail,
                    onPlayEpisode = { req ->
                        vodPlaybackRequest = req.copy(returnScreen = "SERIES_DETAIL")
                        currentScreen = "VOD_PLAYER"
                    },
                    onActorClick = { actorName ->
                        pushDetail(DetailRoute.Actor(name = actorName, sourceSeries = seriesRoute.item))
                    }
                )
            } else {
                popDetail()
            }
        }
        "ACTOR_DETAIL" -> {
            val pl = activePlaylist
            val actorRoute = detailStack.lastOrNull() as? DetailRoute.Actor
            if (pl != null && actorRoute != null) {
                val safeActorMovies = remember(activeMovies, hideAdultContent) {
                    if (hideAdultContent) activeMovies.filter { !isAdultContent(it.category, it.name) } else activeMovies
                }
                val safeActorSeries = remember(activeSeries, hideAdultContent) {
                    if (hideAdultContent) activeSeries.filter { !isAdultContent(it.category, it.name) } else activeSeries
                }
                ActorDetailScreen(
                    actorName = actorRoute.name,
                    playlist = pl,
                    movies = safeActorMovies,
                    seriesList = safeActorSeries,
                    isSeriesLoading = seriesLoading,
                    sourceMovie = actorRoute.sourceMovie,
                    sourceSeries = actorRoute.sourceSeries,
                    onBack = ::popDetail,
                    onMovieClick = { movie -> pushDetail(DetailRoute.Movie(movie)) },
                    onSeriesClick = { series -> pushDetail(DetailRoute.Series(series)) }
                )
            } else {
                popDetail()
            }
        }
        "VOD_PLAYER" -> {
            val req = vodPlaybackRequest
            if (req != null) {
                VodPlayerScreen(
                    request = req,
                    sharedPlayer = sharedPlayer,
                    onBack = {
                        sharedPlayer.stop()
                        currentScreen = req.returnScreen
                    }
                )
            } else {
                currentScreen = "CHANNELS"
            }
        }
        "SETTINGS" -> {
            SettingsScreen(
                playlistId = activePlaylist?.id ?: "default",
                playlist = activePlaylist,
                accountInfo = activeAccountInfo,
                isAccountInfoLoading = isAccountInfoLoading,
                moviesCount = if (moviesLoadedPlaylistId == activePlaylist?.id) activeMovies.size else null,
                seriesCount = if (seriesLoadedPlaylistId == activePlaylist?.id) activeSeries.size else null,
                channels = safeChannels,
                onBack = { currentScreen = "CHANNELS" },
                onChangePlaylist = ::exitToDashboard
            )
        }
    }

    pendingNavAction?.let { (actionText, action) ->
        StopRecordingConfirmDialog(
            recordingTitle = activeNavRec?.title ?: "current channel",
            actionText = actionText,
            onCancel = { pendingNavAction = null },
            onStopAndSwitch = {
                activeNavRec?.let { MediaTransferManager.stopRecording(it.sourceKey) }
                action()
                pendingNavAction = null
            }
        )
    }
}

// --- DASHBOARD SCREEN ---

@Composable
fun DashboardScreen(
    onPlaylistClicked: (Playlist) -> Unit,
    onSettingsClick: () -> Unit,
    onOfflineLibraryClick: () -> Unit = {}
) {
    val context = LocalContext.current
    var playlists by remember { mutableStateOf(loadPlaylists(context)) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingPlaylist by remember { mutableStateOf<Playlist?>(null) }
    val uriHandler = LocalUriHandler.current
    val activeTransfers by MediaTransferManager.activeTransfers.collectAsState()
    val bgColorSetting = getSetting(context, "BG_COLOR", "DARK")
    val rootBgColor = if (bgColorSetting == "BLACK") Color.Black else Color(0xFF070B14)

    LaunchedEffect(playlists) { savePlaylists(context, playlists) }

    Box(modifier = Modifier.fillMaxSize().background(rootBgColor)) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 8.dp)) {

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(28.dp).background(Color.White.copy(alpha = 0.1f), CircleShape), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Tv, contentDescription = "Logo", tint = Color.Red, modifier = Modifier.size(14.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Playlists", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.size(28.dp)) {
                        IconButton(onClick = onOfflineLibraryClick, modifier = Modifier.fillMaxSize()) {
                            Icon(Icons.Default.DownloadForOffline, contentDescription = "Offline Library", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                        if (activeTransfers.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(2.dp)
                                    .size(7.dp)
                                    .background(Color(0xFF4ADE80), CircleShape)
                            )
                        }
                    }
                    IconButton(onClick = onSettingsClick, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 70.dp),
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(playlists) { playlist ->
                    PlaylistCircleItem(
                        name = playlist.name,
                        onClick = { onPlaylistClicked(playlist) },
                        onEdit = { editingPlaylist = playlist; showAddDialog = true },
                        onDelete = { playlists = playlists.filter { it.id != playlist.id } }
                    )
                }

                item {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier.size(70.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.05f)).border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape).clickable { editingPlaylist = null; showAddDialog = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add", tint = Color.Gray, modifier = Modifier.size(28.dp))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Add Playlist", color = Color.Gray, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // Legal & Open Source Disclaimer
            Spacer(modifier = Modifier.height(12.dp))

            Box(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "SimpleIPTV is strictly a media player application.",
                        color = Color.Gray.copy(alpha = 0.6f),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        lineHeight = 10.sp
                    )
                    Text(
                        text = "It does not provide, include, or sell any playlists, streams, or content subscriptions.",
                        color = Color.Gray.copy(alpha = 0.6f),
                        fontSize = 9.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        lineHeight = 10.sp
                    )
                    Text(
                        text = "SimpleIPTV is free and open-source.",
                        color = Color(0xFFE91E63).copy(alpha = 0.8f),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        lineHeight = 10.sp
                    )
                }

                IconButton(
                    onClick = { uriHandler.openUri("https://github.com/mikailakar/SimpleIPTV") },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 8.dp)
                        .size(20.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Code,
                        contentDescription = "GitHub Repository",
                        tint = Color.White.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddPlaylistDialog(
            initialPlaylist = editingPlaylist,
            onDismiss = { showAddDialog = false; editingPlaylist = null },
            onSave = { savedPlaylist ->
                if (editingPlaylist != null) {
                    clearPlaylistCache(context, savedPlaylist.id)
                }
                playlists = if (editingPlaylist == null) playlists + savedPlaylist else playlists.map { if (it.id == savedPlaylist.id) savedPlaylist else it }
                showAddDialog = false; editingPlaylist = null
            }
        )
    }
}

@Composable
fun PlaylistCircleItem(name: String, onClick: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    var menuExpanded by remember { mutableStateOf(false) }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {

        Box(modifier = Modifier.size(70.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(Color(0xFFE91E63).copy(alpha = 0.2f))
                    .clickable { onClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Tv, contentDescription = null, tint = Color(0xFFE91E63), modifier = Modifier.size(28.dp))
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(24.dp)
                    .background(Color(0xFF333A47), CircleShape)
                    .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                    .clickable { menuExpanded = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Edit, contentDescription = "Options", tint = Color.White, modifier = Modifier.size(12.dp))
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }, modifier = Modifier.background(Color(0xFF1E2330))) {
                    DropdownMenuItem(text = { Text("Edit", color = Color.White, fontSize = 12.sp) }, onClick = { menuExpanded = false; onEdit() })
                    DropdownMenuItem(text = { Text("Delete", color = Color.Red, fontSize = 12.sp) }, onClick = { menuExpanded = false; onDelete() })
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = name,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

// --- LOADING SCREEN ---

@Composable
fun LoadingScreen(
    playlist: Playlist,
    onLoaded: (List<Channel>) -> Unit,
    onError: () -> Unit,
    onBackToPlaylists: () -> Unit = onError
) {
    val context = LocalContext.current
    val cancelled = remember(playlist.id) { java.util.concurrent.atomic.AtomicBoolean(false) }

    BackHandler {
        cancelled.set(true)
        onBackToPlaylists()
    }

    LaunchedEffect(playlist.id) {
        try {
            withContext(Dispatchers.IO) {
                val prefs = context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE)

                val objectCacheFile = File(context.filesDir, "${playlist.id}_parsed.dat")
                val lastParseTime = prefs.getLong("LAST_PARSE_${playlist.id}", 0L)
                val updateInterval = getUpdateInterval(context, playlist.id)

                val isCacheValid = updateInterval != 0L && (System.currentTimeMillis() - lastParseTime) < updateInterval

                var finalChannels: List<Channel> = emptyList()

                if (isCacheValid && objectCacheFile.exists()) {
                    try {
                        ObjectInputStream(objectCacheFile.inputStream()).use {
                            @Suppress("UNCHECKED_CAST")
                            finalChannels = it.readObject() as List<Channel>
                        }
                    } catch (e: Exception) {
                        objectCacheFile.delete()
                        e.printStackTrace()
                    }
                }

                if (finalChannels.isEmpty()) {
                    val baseUrl = if (playlist.url.endsWith("/")) playlist.url.dropLast(1) else playlist.url

                    finalChannels = if (playlist.type == "XTREAM") {
                        val apiUrl = "$baseUrl/player_api.php?username=${playlist.username}&password=${playlist.password}"
                        val catJson = URL("$apiUrl&action=get_live_categories").readText()
                        val streamJson = URL("$apiUrl&action=get_live_streams").readText()
                        parseXtreamJson(catJson, streamJson, baseUrl, playlist.username, playlist.password)
                    } else {
                        val downloadedText = URL(playlist.url).readText()
                        parseM3U(downloadedText)
                    }

                    if (finalChannels.isNotEmpty()) {
                        ObjectOutputStream(objectCacheFile.outputStream()).use {
                            it.writeObject(finalChannels)
                        }
                        prefs.edit {
                            putLong(
                                "LAST_PARSE_${playlist.id}",
                                System.currentTimeMillis()
                            )
                        }
                    }
                }

                if (finalChannels.isEmpty()) throw Exception("No channels found")

                withContext(Dispatchers.Main) {
                    if (!cancelled.get()) {
                        onLoaded(finalChannels)
                    }
                }
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            withContext(Dispatchers.Main) {
                if (!cancelled.get()) {
                    Toast.makeText(context, "Failed to load playlist. Check internet connection.", Toast.LENGTH_LONG).show()
                    Log.e("IPTV_ERROR", "Loading Error", e)
                    onError()
                }
            }
        }
    }

    val bgColorSetting = getSetting(context, "BG_COLOR", "DARK")
    val rootBgColor = if (bgColorSetting == "BLACK") Color.Black else Color(0xFF070B14)

    Box(modifier = Modifier.fillMaxSize().background(rootBgColor)) {
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable {
                    cancelled.set(true)
                    onBackToPlaylists()
                }
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back to Playlists",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Playlists",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Column(
            modifier = Modifier.align(Alignment.Center).padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator(color = Color(0xFFFACC15))
            Spacer(modifier = Modifier.height(16.dp))
            Text("Loading channels for '${playlist.name}'...", color = Color.White)
        }
    }
}

// --- CHANNEL LIST SCREEN ---

@Composable
private fun OverlayAnimatedVisibility(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        content()
    }
}

@Composable
fun ChannelListScreen(
    playlistId: String,
    channels: List<Channel>,
    sharedPlayer: ExoPlayer,
    onChannelClick: (Channel, List<Channel>) -> Unit,
    onBack: () -> Unit,
    onBackToPlaylists: () -> Unit = onBack,
    onTabSelected: (String) -> Unit = {},
    onSettingsClick: () -> Unit,
    onDownloadsClick: () -> Unit = {},
    onPlayRecording: (VodPlaybackRequest) -> Unit = {}
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current

    val activeTransfers by MediaTransferManager.activeTransfers.collectAsState()
    val offlineLibrary by MediaTransferManager.offlineLibrary.collectAsState()
    val activeRecording = activeTransfers.values.firstOrNull { it.isRecording }
    val recordings = remember(offlineLibrary) {
        offlineLibrary.filter { it.type == "RECORDING" }
    }

    var favoriteIds by remember {
        val loaded = loadFavorites(context, playlistId)
        val migrated = loaded.map { fav ->
            if (fav.startsWith("http://") || fav.startsWith("https://")) {
                val match = channels.find { ch ->
                    ch.streamUrl == fav ||
                    ch.streamUrl.substringAfterLast("/").substringBefore(".") == fav.substringAfterLast("/").substringBefore(".")
                }
                match?.name ?: fav
            } else {
                fav
            }
        }.distinct()
        if (migrated != loaded) {
            saveFavorites(context, playlistId, migrated)
        }
        mutableStateOf(migrated)
    }

    val catSort = getPlaylistSetting(context, playlistId, "CAT_SORT", "DEFAULT")
    val chanSort = getPlaylistSetting(context, playlistId, "CHAN_SORT", "DEFAULT")
    val bgColorSetting = getSetting(context, "BG_COLOR", "DARK") // Global setting
    val hiddenCats = getHiddenCategories(context, playlistId)

    val rootBgColor = if (bgColorSetting == "BLACK") Color.Black else Color(0xFF070B14)

    val categoryListState = rememberLazyListState()
    val channelListState = rememberLazyListState()

    // Render minimalist UI during Picture-in-Picture mode
    if (isAppInPipMode.value) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            AndroidView(
                factory = { PlayerView(it).apply { player = sharedPlayer; useController = false } },
                modifier = Modifier.fillMaxSize()
            )
        }
        return
    }

    var showMiniControls by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(sharedPlayer.isPlaying) }
    var showEpgDialog by remember { mutableStateOf(false) }

    var previewChannel by remember {
        val lastId = getLastChannelId(context, playlistId)
        mutableStateOf(channels.find { it.id == lastId || it.name == lastId || it.streamUrl == lastId } ?: channels.firstOrNull())
    }

    val playlists = remember { loadPlaylists(context) }
    val currentPlaylist = remember(playlistId) { playlists.find { it.id == playlistId } }
    var epgList by remember { mutableStateOf<List<EpgProgram>>(emptyList()) }
    var isEpgLoading by remember { mutableStateOf(false) }

    LaunchedEffect(showEpgDialog, previewChannel) {
        if (showEpgDialog) {
            isEpgLoading = true
            epgList = fetchXtreamEpg(currentPlaylist, previewChannel)
            isEpgLoading = false
        }
    }

    LaunchedEffect(showMiniControls, isPlaying) {
        if (showMiniControls && isPlaying) {
            delay(3.seconds)
            showMiniControls = false
        }
    }

    DisposableEffect(Unit) {
        if (previewChannel != null && sharedPlayer.playbackState == Player.STATE_IDLE) {
            try {
                val mediaItem = MediaItem.fromUri(previewChannel!!.streamUrl)
                sharedPlayer.setMediaItem(mediaItem)
                sharedPlayer.prepare()
                sharedPlayer.play()
            } catch (e: Exception) { e.printStackTrace() }
        }
        onDispose { }
    }

    var selectedCategory by remember {
        mutableStateOf(
            previewChannel?.let { ch ->
                val savedCategory = getLastCategory(context, playlistId)

                if (savedCategory == "FAVORITES" && (favoriteIds.contains(ch.id) || favoriteIds.contains(ch.name))) {
                    "FAVORITES"
                } else {
                    ch.category
                }
            } ?: "ALL"
        )
    }

    var channelSearchQuery by remember { mutableStateOf("") }
    var categorySearchQuery by remember { mutableStateOf("") }
    var pendingChannelSwitch by remember { mutableStateOf<Channel?>(null) }

    fun requestChannelChange(target: Channel) {
        if (activeRecording != null && target.name != activeRecording.sourceKey) {
            pendingChannelSwitch = target
        } else {
            previewChannel = target
        }
    }

    LaunchedEffect(selectedCategory, previewChannel) {
        saveLastSelection(context, playlistId, selectedCategory, previewChannel?.id)
    }

    LaunchedEffect(previewChannel) {
        previewChannel?.let { channel ->
            val currentPlayingUrl = sharedPlayer.currentMediaItem?.mediaId
            if (currentPlayingUrl != channel.streamUrl) {
                val mediaItem = MediaItem.Builder()
                    .setUri(channel.streamUrl)
                    .setMediaId(channel.streamUrl)
                    .build()

                sharedPlayer.setMediaItem(mediaItem)
                sharedPlayer.prepare()
                sharedPlayer.playWhenReady = true
                isPlaying = true
            }
        }
    }

    var videoWidth by remember { mutableIntStateOf(0) }
    var videoHeight by remember { mutableIntStateOf(0) }
    var videoFps by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(previewChannel) {
        while(true) {
            try {
                val format = sharedPlayer.videoFormat
                if (format != null) {
                    videoWidth = format.width.takeIf { it != -1 } ?: 0
                    videoHeight = format.height.takeIf { it != -1 } ?: 0
                    videoFps = format.frameRate.takeIf { it != -1f } ?: 0f
                } else {
                    videoWidth = 0; videoHeight = 0; videoFps = 0f
                }
            } catch (e: Exception) { e.printStackTrace() }
            delay(1.seconds)
        }
    }

    val customCatOrder = getCustomCategoryOrder(context, playlistId)

    val categories = remember(channels, hiddenCats, catSort, customCatOrder) {
        val baseCats = channels.map { it.category }.distinct().filter { !hiddenCats.contains(it) }
        val sortedCats = when(catSort) {
            "A-Z" -> {
                val nonOther = baseCats.filter { !isUncategorized(it) }.sorted()
                val other = baseCats.filter { isUncategorized(it) }
                nonOther + other
            }
            "Z-A" -> {
                val nonOther = baseCats.filter { !isUncategorized(it) }.sortedDescending()
                val other = baseCats.filter { isUncategorized(it) }
                nonOther + other
            }
            "CUSTOM" -> {
                val baseCatsSet = baseCats.toSet()
                val customSorted = customCatOrder.filter { it in baseCatsSet } + baseCats.filter { it !in customCatOrder }
                val categorized = customSorted.filter { !isUncategorized(it) }
                val uncategorized = customSorted.filter { isUncategorized(it) }
                categorized + uncategorized
            }
            else -> {
                val categorized = baseCats.filter { !isUncategorized(it) }
                val uncategorized = baseCats.filter { isUncategorized(it) }
                categorized + uncategorized
            }
        }
        listOf("ALL", "FAVORITES", "RECORDINGS") + sortedCats
    }

    val filteredCategories = categories.filter { it.contains(categorySearchQuery, ignoreCase = true) }

    val filteredChannels = remember(channels, selectedCategory, channelSearchQuery, hiddenCats, favoriteIds, chanSort) {
        if (selectedCategory == "FAVORITES") {
            val favs = favoriteIds.mapNotNull { id -> channels.find { it.id == id || it.name == id } }
            favs.filter {
                it.name.contains(channelSearchQuery, ignoreCase = true) ||
                        it.number.contains(channelSearchQuery, ignoreCase = true)
            }
        } else {
            channels.filter { channel ->
                val matchesCategory = if (selectedCategory == "ALL") !hiddenCats.contains(channel.category) else channel.category == selectedCategory

                val matchesSearch = channel.name.contains(channelSearchQuery, ignoreCase = true) ||
                        channel.number.contains(channelSearchQuery, ignoreCase = true)

                matchesCategory && matchesSearch
            }.sortedWith(compareBy {
                when(chanSort) {
                    "A-Z" -> it.name
                    "Z-A" -> it.name
                    else -> ""
                }
            }).let { if (chanSort == "Z-A") it.reversed() else it }
        }
    }

    LaunchedEffect(configuration.orientation) {
        val activeCategoryIndex = filteredCategories.indexOf(selectedCategory)
        if (activeCategoryIndex > 0) {
            categoryListState.scrollToItem((activeCategoryIndex - 2).coerceAtLeast(0))
        }

        val activeChannelIndex = filteredChannels.indexOf(previewChannel)
        if (activeChannelIndex != -1) {
            channelListState.scrollToItem((activeChannelIndex - 3).coerceAtLeast(0))
        }
    }

    LaunchedEffect(selectedCategory) {
        val activeChannelIndex = filteredChannels.indexOf(previewChannel)

        if (activeChannelIndex != -1) {
            channelListState.scrollToItem((activeChannelIndex - 3).coerceAtLeast(0))
        } else {
            channelListState.scrollToItem(0)
        }
    }

    BackHandler(onBack = onBack)

    Box(modifier = Modifier.fillMaxSize().background(rootBgColor)) {

        Column(modifier = Modifier.fillMaxSize().padding(vertical = 4.dp)) {

            PlaylistTopHeader(
                activeTab = "LIVE",
                onTabSelected = onTabSelected,
                onBackToPlaylists = onBackToPlaylists,
                onSettingsClick = onSettingsClick,
                onExitApp = onBack,
                activeRecording = activeRecording,
                onStopRecordingClick = { activeRecording?.let { MediaTransferManager.stopRecording(it.sourceKey) } },
                onDownloadsClick = onDownloadsClick,
                hasActiveDownload = activeTransfers.values.any { !it.isRecording && it.playlistId == playlistId }
            )

            Spacer(modifier = Modifier.height(4.dp))

            if (configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {

                // Landscape Layout
                Row(modifier = Modifier.fillMaxSize()) {

                    Column(modifier = Modifier.weight(0.15f).fillMaxHeight()) {
                        Box(modifier = Modifier.padding(horizontal = 8.dp)) {
                            DarkSearchField(categorySearchQuery, "Search Category") { categorySearchQuery = it }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        LazyColumn(state = categoryListState) {
                            items(filteredCategories) { cat ->
                                val isBrowsing = selectedCategory == cat
                                val isPlaying = previewChannel?.category == cat

                                val count = when(cat) {
                                    "ALL" -> channels.size
                                    "FAVORITES" -> favoriteIds.size
                                    "RECORDINGS" -> recordings.size
                                    else -> channels.count { it.category == cat }
                                }.toString()

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedCategory = cat }
                                        .background(if (isBrowsing) Color.White.copy(alpha = 0.1f) else Color.Transparent)
                                        .padding(vertical = 4.dp, horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (cat == "FAVORITES") {
                                        Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFACC15), modifier = Modifier.size(10.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                    } else if (cat == "RECORDINGS") {
                                        Icon(Icons.Default.FiberManualRecord, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(10.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }

                                    Text(
                                        text = cat,
                                        color = if (isBrowsing || isPlaying) Color.White else Color.Gray,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                        lineHeight = 10.sp
                                    )

                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(count, color = Color.Gray, fontSize = 8.sp)

                                    if (isPlaying) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Box(modifier = Modifier.width(2.dp).height(10.dp).background(Color(0xFFE91E63)))
                                    }
                                }
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(0.25f).fillMaxHeight()) {
                        DarkSearchField(channelSearchQuery, if (selectedCategory == "RECORDINGS") "Search Recordings" else "Search Channels") { channelSearchQuery = it }
                        Spacer(modifier = Modifier.height(4.dp))
                        LazyColumn(state = channelListState) {
                            if (selectedCategory == "RECORDINGS") {
                                val filteredRecs = recordings.filter { it.title.contains(channelSearchQuery, ignoreCase = true) }
                                if (filteredRecs.isEmpty()) {
                                    item {
                                        Text("No recordings yet.", color = Color.Gray, fontSize = 9.sp, modifier = Modifier.padding(12.dp))
                                    }
                                } else {
                                    items(filteredRecs, key = { it.id }) { rec ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    onPlayRecording(
                                                        VodPlaybackRequest(
                                                            title = rec.title,
                                                            subtitle = "Recording • ${formatUniversalDateTime(rec.createdAtMs)}",
                                                            uri = Uri.fromFile(File(rec.filePath)).toString(),
                                                            mediaKey = "offline_${rec.id}",
                                                            posterUrl = rec.posterUrl,
                                                            returnScreen = "CHANNELS"
                                                        )
                                                    )
                                                }
                                                .padding(vertical = 5.dp, horizontal = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (!rec.posterUrl.isNullOrBlank()) {
                                                SubcomposeAsyncImage(
                                                    model = rec.posterUrl,
                                                    contentDescription = rec.title,
                                                    modifier = Modifier.size(16.dp).clip(RoundedCornerShape(3.dp)),
                                                    error = { Icon(Icons.Default.FiberManualRecord, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(10.dp)) }
                                                )
                                            } else {
                                                Icon(Icons.Default.FiberManualRecord, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(10.dp))
                                            }
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = rec.title,
                                                    color = Color.White,
                                                    fontSize = 9.sp,
                                                    lineHeight = 11.sp,
                                                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${formatUniversalDateTime(rec.createdAtMs)} • ${formatFileSize(rec.sizeBytes)}",
                                                    color = Color.Gray,
                                                    fontSize = 7.5.sp,
                                                    lineHeight = 9.sp,
                                                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                                )
                                            }
                                            IconButton(
                                                onClick = { MediaTransferManager.deleteOfflineItem(context, rec.id) },
                                                modifier = Modifier.size(20.dp)
                                            ) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFEF4444), modifier = Modifier.size(12.dp))
                                            }
                                        }
                                    }
                                }
                            } else {
                                items(filteredChannels) { channel ->
                                    val isPreviewed = previewChannel?.id == channel.id
                                    val isFavorite = favoriteIds.contains(channel.id) || favoriteIds.contains(channel.name)
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clickable { requestChannelChange(channel) }
                                            .background(if (isPreviewed) Color.White.copy(alpha = 0.05f) else Color.Transparent)
                                            .padding(vertical = 3.dp, horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(channel.number, color = Color.Gray, fontSize = 8.sp, modifier = Modifier.width(24.dp))

                                        if (isFavorite && selectedCategory != "FAVORITES") {
                                            Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFACC15), modifier = Modifier.size(12.dp))
                                        } else if (!channel.logoUrl.isNullOrBlank()) {
                                            SubcomposeAsyncImage(model = channel.logoUrl, contentDescription = channel.name, modifier = Modifier.size(12.dp).clip(RoundedCornerShape(2.dp)), error = { Icon(Icons.Default.Tv, contentDescription = null, tint = Color.White.copy(alpha = 0.8f)) })
                                        } else {
                                            Icon(Icons.Default.Tv, contentDescription = null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(12.dp))
                                        }

                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(channel.name, color = Color.White, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(0.60f).fillMaxHeight()) {

                        val scope = rememberCoroutineScope()
                        val swipeProgress = remember { Animatable(0f) }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .graphicsLayer {
                                    transformOrigin = TransformOrigin(0.5f, 1f)

                                    val scale = (1f + (-swipeProgress.value / 300f)).coerceIn(1f, 1.15f)
                                    scaleX = scale
                                    scaleY = scale
                                }
                                .pointerInput(Unit) {
                                    detectVerticalDragGestures(
                                        onDragEnd = {
                                            scope.launch {
                                                if (swipeProgress.value < -120f) {
                                                    previewChannel?.let { onChannelClick(it, filteredChannels) }
                                                } else {
                                                    swipeProgress.animateTo(0f)
                                                }
                                            }
                                        },
                                        onVerticalDrag = { _, dragAmount ->
                                            scope.launch {
                                                swipeProgress.snapTo((swipeProgress.value + dragAmount).coerceIn(-200f, 0f))
                                            }
                                        }
                                    )
                                }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { showMiniControls = !showMiniControls }
                        ) {
                            AndroidView(
                                factory = { PlayerView(it).apply { player = sharedPlayer; useController = false } },
                                modifier = Modifier.fillMaxSize()
                            )

                            OverlayAnimatedVisibility(
                                visible = showMiniControls,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(32.dp), verticalAlignment = Alignment.CenterVertically) {

                                        IconButton(
                                            onClick = {
                                                if (sharedPlayer.isPlaying) sharedPlayer.pause() else sharedPlayer.play()
                                                isPlaying = sharedPlayer.isPlaying
                                            },
                                            modifier = Modifier.size(48.dp).background(Color.Black.copy(alpha = 0.4f), CircleShape)
                                        ) {
                                            Icon(
                                                if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                contentDescription = "Play/Pause",
                                                tint = Color.White,
                                                modifier = Modifier.size(32.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                showMiniControls = false
                                                previewChannel?.let { onChannelClick(it, filteredChannels) }
                                            },
                                            modifier = Modifier.size(48.dp).background(Color.Black.copy(alpha = 0.4f), CircleShape)
                                        ) {
                                            Icon(Icons.Default.Fullscreen, contentDescription = "Fullscreen", tint = Color.White, modifier = Modifier.size(32.dp))
                                        }

                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(modifier = Modifier.fillMaxWidth().padding(end = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = previewChannel?.name ?: "", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(modifier = Modifier.size(6.dp).background(Color.Red, CircleShape))
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                if (videoWidth > 0 && videoHeight > 0) {
                                    val badge = when { videoHeight >= 2160 -> "4K"; videoHeight >= 1440 -> "2K"; videoHeight >= 1080 -> "FHD"; videoHeight >= 720 -> "HD"; else -> "SD" }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(modifier = Modifier.background(Color.White.copy(alpha = 0.1f), RoundedCornerShape(4.dp)).padding(horizontal = 4.dp, vertical = 2.dp)) { Text(badge, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold) }
                                        Box(modifier = Modifier.background(Color.White.copy(alpha = 0.1f), RoundedCornerShape(4.dp)).padding(horizontal = 4.dp, vertical = 2.dp)) { Text("${videoWidth}x${videoHeight}", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.SemiBold) }
                                        if (videoFps > 0f) Box(modifier = Modifier.background(Color.White.copy(alpha = 0.1f), RoundedCornerShape(4.dp)).padding(horizontal = 4.dp, vertical = 2.dp)) { Text("${videoFps.toInt()} FPS", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.SemiBold) }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                val isCurrentFav = favoriteIds.contains(previewChannel?.id) || favoriteIds.contains(previewChannel?.name)
                                val currentRecTransfer = previewChannel?.let { activeTransfers[it.name] }?.takeIf { it.isRecording }

                                RecordButton(
                                    recordingTransfer = currentRecTransfer,
                                    onClick = {
                                        previewChannel?.let { ch ->
                                            if (currentRecTransfer != null) {
                                                MediaTransferManager.stopRecording(ch.name)
                                            } else {
                                                MediaTransferManager.startRecording(context, playlistId, ch)
                                            }
                                        }
                                    }
                                )

                                IconButton(
                                    onClick = { showEpgDialog = true },
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.FormatListBulleted,
                                        contentDescription = "EPG",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        previewChannel?.let { ch ->
                                            val newFavorites = if (isCurrentFav) favoriteIds.filter { it != ch.id && it != ch.name } else favoriteIds + ch.name
                                            favoriteIds = newFavorites; saveFavorites(context, playlistId, newFavorites)
                                        }
                                    },
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Star,
                                        contentDescription = "Favorite",
                                        tint = if (isCurrentFav) Color(0xFFFACC15) else Color.White.copy(alpha = 0.4f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

            } else {

                // Portrait Layout
                Column(modifier = Modifier.fillMaxSize()) {

                    val scope = rememberCoroutineScope()
                    val swipeProgress = remember { Animatable(0f) }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .graphicsLayer {
                                transformOrigin = TransformOrigin(0.5f, 1f)
                                val scale = (1f + (-swipeProgress.value / 300f)).coerceIn(1f, 1.15f)
                                scaleX = scale
                                scaleY = scale
                            }
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragEnd = {
                                        scope.launch {
                                            if (swipeProgress.value < -120f) {
                                                previewChannel?.let { onChannelClick(it, filteredChannels) }
                                            } else {
                                                swipeProgress.animateTo(0f)
                                            }
                                        }
                                    },
                                    onVerticalDrag = { _, dragAmount ->
                                        scope.launch {
                                            swipeProgress.snapTo((swipeProgress.value + dragAmount).coerceIn(-200f, 0f))
                                        }
                                    }
                                )
                            }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { showMiniControls = !showMiniControls }
                    ) {
                        AndroidView(
                            factory = { PlayerView(it).apply { player = sharedPlayer; useController = false } },
                            modifier = Modifier.fillMaxSize()
                        )

                        OverlayAnimatedVisibility(
                            visible = showMiniControls,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(32.dp), verticalAlignment = Alignment.CenterVertically) {

                                    IconButton(
                                        onClick = {
                                            if (sharedPlayer.isPlaying) sharedPlayer.pause() else sharedPlayer.play()
                                            isPlaying = sharedPlayer.isPlaying
                                        },
                                        modifier = Modifier.size(48.dp).background(Color.Black.copy(alpha = 0.4f), CircleShape)
                                    ) {
                                        Icon(
                                            if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                            contentDescription = "Play/Pause",
                                            tint = Color.White,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            showMiniControls = false
                                            previewChannel?.let { onChannelClick(it, filteredChannels) }
                                        },
                                        modifier = Modifier.size(48.dp).background(Color.Black.copy(alpha = 0.4f), CircleShape)
                                    ) {
                                        Icon(Icons.Default.Fullscreen, contentDescription = "Fullscreen", tint = Color.White, modifier = Modifier.size(32.dp))
                                    }

                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Column(modifier = Modifier.fillMaxSize()) {

                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = previewChannel?.name ?: "", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (videoWidth > 0 && videoHeight > 0) {
                                    val badge = when { videoHeight >= 2160 -> "4K"; videoHeight >= 1440 -> "2K"; videoHeight >= 1080 -> "FHD"; videoHeight >= 720 -> "HD"; else -> "SD" }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(badge, color = Color.Gray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        Text("${videoWidth}x${videoHeight}", color = Color.Gray, fontSize = 10.sp)
                                        if (videoFps > 0f) {
                                            Text("${videoFps.toInt()} FPS", color = Color.Gray, fontSize = 10.sp)
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                val isCurrentFav = favoriteIds.contains(previewChannel?.id) || favoriteIds.contains(previewChannel?.name)
                                val currentRecTransfer = previewChannel?.let { activeTransfers[it.name] }?.takeIf { it.isRecording }

                                RecordButton(
                                    recordingTransfer = currentRecTransfer,
                                    onClick = {
                                        previewChannel?.let { ch ->
                                            if (currentRecTransfer != null) {
                                                MediaTransferManager.stopRecording(ch.name)
                                            } else {
                                                MediaTransferManager.startRecording(context, playlistId, ch)
                                            }
                                        }
                                    }
                                )

                                IconButton(
                                    onClick = { showEpgDialog = true },
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.FormatListBulleted,
                                        contentDescription = "EPG",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        previewChannel?.let { ch ->
                                            val newFavorites = if (isCurrentFav) favoriteIds.filter { it != ch.id && it != ch.name } else favoriteIds + ch.name
                                            favoriteIds = newFavorites; saveFavorites(context, playlistId, newFavorites)
                                        }
                                    },
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Star,
                                        contentDescription = "Favorite",
                                        tint = if (isCurrentFav) Color(0xFFFACC15) else Color.White.copy(alpha = 0.4f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        var isShowingCategories by remember { mutableStateOf(false) }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                .clickable { isShowingCategories = !isShowingCategories }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(imageVector = if (isShowingCategories) Icons.AutoMirrored.Filled.ArrowBack else Icons.Default.Menu, contentDescription = "Categories", tint = Color.White)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(text = if (isShowingCategories) "Select Category" else selectedCategory, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        if (isShowingCategories) {
                            DarkSearchField(categorySearchQuery, "Search Category") { categorySearchQuery = it }
                        } else {
                            DarkSearchField(channelSearchQuery, if (selectedCategory == "RECORDINGS") "Search Recordings" else "Search Channels") { channelSearchQuery = it }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            state = if (isShowingCategories) categoryListState else channelListState
                        ) {
                            if (isShowingCategories) {
                                items(filteredCategories) { cat ->
                                    val isSelected = selectedCategory == cat
                                    val isPlaying = previewChannel?.category == cat

                                    val count = when(cat) {
                                        "ALL" -> channels.size
                                        "FAVORITES" -> favoriteIds.size
                                        "RECORDINGS" -> recordings.size
                                        else -> channels.count { it.category == cat }
                                    }.toString()

                                    Row(
                                        modifier = Modifier.fillMaxWidth().clickable { selectedCategory = cat; isShowingCategories = false }
                                            .background(if (isSelected) Color.White.copy(alpha = 0.1f) else Color.Transparent)
                                            .padding(vertical = 12.dp, horizontal = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (cat == "FAVORITES") {
                                            Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFACC15), modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(12.dp))
                                        } else if (cat == "RECORDINGS") {
                                            Icon(Icons.Default.FiberManualRecord, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(12.dp))
                                        }

                                        Text(
                                            text = cat,
                                            color = if (isSelected || isPlaying) Color.White else Color.Gray,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )

                                        Text(count, color = Color.Gray, fontSize = 12.sp)

                                        if (isPlaying) {
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Box(modifier = Modifier.width(3.dp).height(14.dp).background(Color(0xFFE91E63)))
                                        }
                                    }
                                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.05f)))
                                }
                            } else if (selectedCategory == "RECORDINGS") {
                                val filteredRecs = recordings.filter { it.title.contains(channelSearchQuery, ignoreCase = true) }
                                if (filteredRecs.isEmpty()) {
                                    item {
                                        Text("No recordings yet. Tap the record button while watching Live TV.", color = Color.Gray, fontSize = 12.sp, modifier = Modifier.padding(16.dp))
                                    }
                                } else {
                                    items(filteredRecs, key = { it.id }) { rec ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth().clickable {
                                                onPlayRecording(
                                                    VodPlaybackRequest(
                                                        title = rec.title,
                                                        subtitle = "Recording • ${formatUniversalDateTime(rec.createdAtMs)}",
                                                        uri = Uri.fromFile(File(rec.filePath)).toString(),
                                                        mediaKey = "offline_${rec.id}",
                                                        posterUrl = rec.posterUrl,
                                                        returnScreen = "CHANNELS"
                                                    )
                                                )
                                            }.padding(vertical = 12.dp, horizontal = 16.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (!rec.posterUrl.isNullOrBlank()) {
                                                SubcomposeAsyncImage(
                                                    model = rec.posterUrl,
                                                    contentDescription = rec.title,
                                                    modifier = Modifier.size(22.dp).clip(RoundedCornerShape(4.dp)),
                                                    error = { Icon(Icons.Default.FiberManualRecord, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp)) }
                                                )
                                            } else {
                                                Icon(Icons.Default.FiberManualRecord, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = rec.title,
                                                    color = Color.White,
                                                    fontSize = 14.sp,
                                                    lineHeight = 16.sp,
                                                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${formatUniversalDateTime(rec.createdAtMs)} • ${formatFileSize(rec.sizeBytes)}",
                                                    color = Color.Gray,
                                                    fontSize = 10.sp,
                                                    lineHeight = 12.sp,
                                                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                                )
                                            }
                                            IconButton(onClick = { MediaTransferManager.deleteOfflineItem(context, rec.id) }, modifier = Modifier.size(28.dp)) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.05f)))
                                    }
                                }
                            } else {
                                items(filteredChannels) { channel ->
                                    val isPreviewed = previewChannel?.id == channel.id
                                    val isFavorite = favoriteIds.contains(channel.id) || favoriteIds.contains(channel.name)

                                    Row(
                                        modifier = Modifier.fillMaxWidth().clickable { requestChannelChange(channel) }
                                            .background(if (isPreviewed) Color.White.copy(alpha = 0.1f) else Color.Transparent)
                                            .padding(vertical = 12.dp, horizontal = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(channel.number, color = Color.Gray, fontSize = 12.sp, modifier = Modifier.width(32.dp))

                                        if (isFavorite && selectedCategory != "FAVORITES") {
                                            Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFACC15), modifier = Modifier.size(16.dp))
                                        } else if (!channel.logoUrl.isNullOrBlank()) {
                                            SubcomposeAsyncImage(model = channel.logoUrl, contentDescription = channel.name, modifier = Modifier.size(16.dp).clip(RoundedCornerShape(2.dp)), error = { Icon(Icons.Default.Tv, contentDescription = null, tint = Color.White.copy(alpha = 0.8f)) })
                                        } else {
                                            Icon(Icons.Default.Tv, contentDescription = null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
                                        }

                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(channel.name, color = Color.White, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    }
                                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.05f)))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Program Guide Dialog
    if (showEpgDialog) {
        Dialog(onDismissRequest = { showEpgDialog = false }) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF1E1E2A)
            ) {
                Column(modifier = Modifier.padding(12.dp).fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Program Guide", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(previewChannel?.name ?: "Unknown Channel", color = Color(0xFFE91E63), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        }
                        IconButton(onClick = { showEpgDialog = false }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.Gray, modifier = Modifier.size(18.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Box(
                        modifier = Modifier.fillMaxWidth().height(350.dp).background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isEpgLoading) {
                            CircularProgressIndicator(color = Color(0xFFE91E63), modifier = Modifier.size(24.dp))
                        } else if (epgList.isEmpty()) {
                            Text("No EPG data currently available.", color = Color.Gray, fontSize = 10.sp)
                        } else {
                            LazyColumn(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                                items(epgList) { prog ->
                                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                                        Text("${prog.start}\n${prog.end}", color = Color(0xFFFACC15), fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(36.dp), lineHeight = 12.sp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(prog.title, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            if (prog.description.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(prog.description, color = Color.Gray, fontSize = 9.sp, lineHeight = 11.sp)
                                            }
                                        }
                                    }
                                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.05f)))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingChannelSwitch?.let { target ->
        StopRecordingConfirmDialog(
            recordingTitle = activeRecording?.title ?: "current channel",
            onCancel = { pendingChannelSwitch = null },
            onStopAndSwitch = {
                activeRecording?.let { MediaTransferManager.stopRecording(it.sourceKey) }
                previewChannel = target
                pendingChannelSwitch = null
            }
        )
    }
}

@Composable
fun RecordButton(
    recordingTransfer: ActiveTransfer?,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (recordingTransfer != null) {
            Text(
                text = formatDuration(recordingTransfer.elapsedSec),
                color = Color(0xFFFCA5A5),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .background(Color.White.copy(alpha = 0.15f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(Color(0xFFEF4444), RoundedCornerShape(2.dp))
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .background(Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(Color(0xFFEF4444), CircleShape)
                )
            }
        }
    }
}

@Composable
fun StopRecordingConfirmDialog(
    recordingTitle: String,
    actionText: String = "change channel",
    onCancel: () -> Unit,
    onStopAndSwitch: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = Color(0xFF1E2330),
        title = { Text("Recording in Progress", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold) },
        text = {
            Text(
                "Stop recording \"$recordingTitle\" and $actionText?",
                color = Color.LightGray,
                fontSize = 12.sp
            )
        },
        confirmButton = {
            TextButton(onClick = onStopAndSwitch) {
                Text("Stop Recording", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) {
                Text("Cancel", color = Color.Gray)
            }
        }
    )
}

@Composable
fun DarkSearchField(value: String, placeholder: String, onValueChange: (String) -> Unit) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = TextStyle(color = Color.White, fontSize = 9.sp),
        cursorBrush = SolidColor(Color.White),
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp)
            .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(8.dp)),
        decorationBox = { innerTextField ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(placeholder, color = Color.Gray, fontSize = 9.sp)
                }
                innerTextField()
            }
        }
    )
}

// --- SETTINGS SCREEN ---

@Composable
fun SettingRow(title: String, currentLabel: String, options: List<Pair<String, Any>>, onSelect: (Any) -> Unit) {
    var showDialog by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth().clickable { showDialog = true }.padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = Color.White, fontSize = 12.sp)
        Text(currentLabel, color = Color.Gray, fontSize = 10.sp)
    }
    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.1f)))

    if (showDialog) {
        Dialog(onDismissRequest = { showDialog = false }) {
            Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFF1E1E2A)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Spacer(modifier = Modifier.height(12.dp))
                    options.forEach { (label, data) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { onSelect(data); showDialog = false }.height(36.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = (currentLabel == label), onClick = { onSelect(data); showDialog = false })
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(label, fontSize = 12.sp, color = Color.White)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Text("Cancel", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE91E63), modifier = Modifier.clickable { showDialog = false }.padding(4.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun ToggleRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = Color.White, fontSize = 12.sp)
        Box(
            modifier = Modifier.requiredHeight(14.dp).wrapContentWidth(unbounded = true).offset(x = 10.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            Switch(
                checked = checked, 
                onCheckedChange = onCheckedChange,
                modifier = Modifier.scale(0.65f),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White, 
                    checkedTrackColor = Color(0xFFE91E63),
                    uncheckedThumbColor = Color.Gray,
                    uncheckedTrackColor = Color(0xFF333A47)
                )
            )
        }
    }
    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.1f)))
}

@Composable
fun SettingsScreen(
    playlistId: String,
    playlist: Playlist? = null,
    accountInfo: PlaylistAccountInfo? = null,
    isAccountInfoLoading: Boolean = false,
    moviesCount: Int? = null,
    seriesCount: Int? = null,
    channels: List<Channel>,
    onBack: () -> Unit,
    onChangePlaylist: () -> Unit
) {
    val context = LocalContext.current
    var showCreditsDialog by remember { mutableStateOf(false) }

    var localAccountInfo by remember(playlistId, accountInfo) { mutableStateOf(accountInfo) }
    var localInfoLoading by remember(playlistId, isAccountInfoLoading) { mutableStateOf(isAccountInfoLoading) }

    LaunchedEffect(playlist?.id) {
        if (playlist != null && playlist.type == "XTREAM" && localAccountInfo == null) {
            localInfoLoading = true
            localAccountInfo = fetchPlaylistAccountInfo(context, playlist)
            localInfoLoading = false
        }
    }

    var catSort by remember { mutableStateOf(getPlaylistSetting(context, playlistId, "CAT_SORT", "DEFAULT")) }
    var chanSort by remember { mutableStateOf(getPlaylistSetting(context, playlistId, "CHAN_SORT", "DEFAULT")) }
    var updateInterval by remember { mutableLongStateOf(getUpdateInterval(context, playlistId)) }

    var bgColorSetting by remember { mutableStateOf(getSetting(context, "BG_COLOR", "DARK")) }
    var hideAdultContent by remember { mutableStateOf(getSetting(context, "HIDE_ADULT_CONTENT", "true").toBoolean()) }

    var showHideDialog by remember { mutableStateOf(false) }
    var hiddenCats by remember { mutableStateOf(getHiddenCategories(context, playlistId)) }

    var showCatReorderDialog by remember { mutableStateOf(false) }
    var showFavReorderDialog by remember { mutableStateOf(false) }

    val allCategories = remember(channels) { channels.map { it.category }.distinct() }
    val defaultCategories = remember(channels) {
        allCategories.filter { !isUncategorized(it) } + allCategories.filter { isUncategorized(it) }
    }
    var favoriteIds by remember {
        val loaded = loadFavorites(context, playlistId)
        val migrated = loaded.map { fav ->
            if (fav.startsWith("http://") || fav.startsWith("https://")) {
                val match = channels.find { ch ->
                    ch.streamUrl == fav ||
                    ch.streamUrl.substringAfterLast("/").substringBefore(".") == fav.substringAfterLast("/").substringBefore(".")
                }
                match?.name ?: fav
            } else {
                fav
            }
        }.distinct()
        if (migrated != loaded) {
            saveFavorites(context, playlistId, migrated)
        }
        mutableStateOf(migrated)
    }

    val rootBgColor = if (bgColorSetting == "BLACK") Color.Black else Color(0xFF070B14)
    val scrollState = rememberScrollState()
    var showStickyHeader by remember { mutableStateOf(true) }
    var lastScrollValue by remember { mutableIntStateOf(0) }

    LaunchedEffect(scrollState.value) {
        val current = scrollState.value
        if (current == 0) {
            showStickyHeader = true
        } else if (current < lastScrollValue - 4) {
            showStickyHeader = true
        } else if (current > lastScrollValue + 4) {
            showStickyHeader = false
        }
        lastScrollValue = current
    }

    BackHandler(onBack = onBack)

    Box(modifier = Modifier.fillMaxSize().background(rootBgColor)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Spacer(modifier = Modifier.height(36.dp))

            PlaylistInfoCard(
                playlist = playlist,
                accountInfo = localAccountInfo,
                isLoading = localInfoLoading,
                liveCount = channels.size,
                moviesCount = moviesCount,
                seriesCount = seriesCount
            )



        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onChangePlaylist).padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Change Playlist", color = Color.White, fontSize = 12.sp)
            Text("Logout", color = Color.Gray, fontSize = 10.sp)
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.1f)))

        SettingRow("Category Sorting", currentLabel = catSort, options = listOf("DEFAULT" to "DEFAULT", "A-Z" to "A-Z", "Z-A" to "Z-A", "CUSTOM" to "CUSTOM")) { sort ->
            catSort = sort as String
            savePlaylistSetting(context, playlistId, "CAT_SORT", sort)
            if (sort == "CUSTOM") showCatReorderDialog = true
        }

        // Custom Category Reordering UI
        if (catSort == "CUSTOM") {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { showCatReorderDialog = true }.padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Reorder Categories", color = Color(0xFFFACC15), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("EDIT", color = Color.Gray, fontSize = 10.sp)
            }
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.1f)))
        }

        SettingRow("Live Channel Sorting", currentLabel = chanSort, options = listOf("DEFAULT" to "DEFAULT", "A-Z" to "A-Z", "Z-A" to "Z-A")) { sort ->
            chanSort = sort as String; savePlaylistSetting(context, playlistId, "CHAN_SORT", sort)
        }

        Row(
            modifier = Modifier.fillMaxWidth().clickable { showFavReorderDialog = true }.padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Reorder Favorite Channels", color = Color.White, fontSize = 12.sp)
            Text("CUSTOM", color = Color.Gray, fontSize = 10.sp)
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.1f)))

        Row(
            modifier = Modifier.fillMaxWidth().clickable { showHideDialog = true }.padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Hide Categories", color = Color.White, fontSize = 12.sp)
            Text("${hiddenCats.size} Hidden", color = Color.Gray, fontSize = 10.sp)
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.1f)))

        val intervalLabel = when(updateInterval) { 0L -> "Everytime" ; 3600000L -> "Every Hour" ; 172800000L -> "Every 2 Days" ; else -> "Everyday" }
        SettingRow("Update Playlist Time", currentLabel = intervalLabel, options = listOf("Everytime" to 0L, "Every Hour" to 3600000L, "Everyday" to 86400000L, "Every 2 Days" to 172800000L)) { ms ->
            updateInterval = ms as Long; saveUpdateInterval(context, playlistId, ms)
        }

        SettingRow("Background Color", currentLabel = bgColorSetting, options = listOf("DARK" to "DARK", "BLACK" to "BLACK")) { color ->
            bgColorSetting = color as String
            saveSetting(context, "BG_COLOR", color)
        }

        ToggleRow("Hide Adult Content", hideAdultContent) { checked ->
            hideAdultContent = checked
            saveSetting(context, "HIDE_ADULT_CONTENT", checked.toString())
        }
        
        Row(
            modifier = Modifier.fillMaxWidth().clickable { showCreditsDialog = true }.padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Credits", color = Color.White, fontSize = 12.sp)
            Icon(Icons.Default.Code, contentDescription = "Credits", tint = Color.Gray, modifier = Modifier.size(16.dp))
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.1f)))
    }

        AnimatedVisibility(
            visible = showStickyHeader,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(rootBgColor.copy(alpha = 0.96f))
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White, modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text("Settings", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
    // Credits & Open Source Dialog
    if (showCreditsDialog) {
        CreditsDialog(onDismiss = { showCreditsDialog = false })
    }


    if (showCatReorderDialog) {
        val savedOrder = getCustomCategoryOrder(context, playlistId)
        val initialList = if (savedOrder.isNotEmpty()) {
            val known = savedOrder.filter { allCategories.contains(it) }
            val remaining = allCategories.filter { !known.contains(it) }
            val combined = known + remaining
            combined.filter { !isUncategorized(it) } + combined.filter { isUncategorized(it) }
        } else {
            defaultCategories
        }

        ReorderDialog(
            title = "Reorder Categories",
            items = initialList,
            itemLabel = { it },
            defaultItems = defaultCategories,
            onDismiss = { showCatReorderDialog = false }
        ) { newList ->
            saveCustomCategoryOrder(context, playlistId, newList)
        }
    }

    if (showFavReorderDialog) {
        val favoriteChannels = favoriteIds.mapNotNull { id -> channels.find { it.id == id || it.name == id } }
        ReorderDialog(title = "Reorder Favorites", items = favoriteChannels, itemLabel = { it.name }, onDismiss = { showFavReorderDialog = false }) { newList ->
            val newIds = newList.map { it.name }
            favoriteIds = newIds
            saveFavorites(context, playlistId, newIds)
        }
    }

    if (showHideDialog) {
        Dialog(onDismissRequest = { showHideDialog = false }) {
            Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFF1E1E2A)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Hide Categories", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("Done", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE91E63), modifier = Modifier.clickable { showHideDialog = false }.padding(4.dp))
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                        items(allCategories) { cat ->
                            val isHidden = hiddenCats.contains(cat)
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    val newSet = if (isHidden) hiddenCats - cat else hiddenCats + cat
                                    hiddenCats = newSet
                                    saveHiddenCategories(context, playlistId, newSet)
                                }.height(36.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = isHidden, onCheckedChange = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(cat, fontSize = 12.sp, color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- FULLSCREEN VIDEO PLAYER ---

@Composable
fun VideoPlayerScreen(
    playlistId: String,
    sharedPlayer: ExoPlayer,
    currentChannel: Channel?,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onNextChannel: () -> Unit,
    onPrevChannel: () -> Unit,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? android.app.Activity
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var volume by remember { mutableFloatStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()) }
    val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).toFloat()

    var previousVolume by remember { mutableFloatStateOf(maxVolume / 3f) }

    DisposableEffect(context) {
        val volumeReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action == "android.media.VOLUME_CHANGED_ACTION") {
                    volume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()
                }
            }
        }

        ContextCompat.registerReceiver(
            context,
            volumeReceiver,
            IntentFilter("android.media.VOLUME_CHANGED_ACTION"),
            ContextCompat.RECEIVER_EXPORTED
        )

        onDispose {
            context.unregisterReceiver(volumeReceiver)
        }
    }

    var brightness by remember { mutableFloatStateOf(activity?.window?.attributes?.screenBrightness?.takeIf { it >= 0 } ?: 0.5f) }

    var isPlaying by remember { mutableStateOf(sharedPlayer.isPlaying) }
    var showControls by remember { mutableStateOf(false) }
    var localIsFavorite by remember(currentChannel, isFavorite) { mutableStateOf(isFavorite) }

    var showEpgDialog by remember { mutableStateOf(false) }
    val playlists = remember { loadPlaylists(context) }
    val currentPlaylist = remember(playlistId) { playlists.find { it.id == playlistId } }
    var epgList by remember { mutableStateOf<List<EpgProgram>>(emptyList()) }
    var isEpgLoading by remember { mutableStateOf(false) }

    val volumeInteractionSource = remember { MutableInteractionSource() }
    var isVolumeActive by remember { mutableStateOf(false) }

    val brightnessInteractionSource = remember { MutableInteractionSource() }
    var isBrightnessActive by remember { mutableStateOf(false) }

    var isNativeDialogOpen by remember { mutableStateOf(false) }
    val isAnyDialogOpen = showEpgDialog || isNativeDialogOpen

    val isSliderActive by rememberUpdatedState(isVolumeActive || isBrightnessActive)

    LaunchedEffect(showEpgDialog, currentChannel) {
        if (showEpgDialog) {
            isEpgLoading = true
            epgList = fetchXtreamEpg(currentPlaylist, currentChannel)
            isEpgLoading = false
        }
    }

    var resizeMode by remember { mutableIntStateOf(getSavedResizeMode(context)) }

    DisposableEffect(sharedPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlayingState: Boolean) {
                isPlaying = isPlayingState
            }
        }
        sharedPlayer.addListener(listener)

        onDispose {
            sharedPlayer.removeListener(listener)
        }
    }

    LaunchedEffect(showControls, isPlaying, isAnyDialogOpen, isVolumeActive, isBrightnessActive) {
        if (showControls && isPlaying && !isAnyDialogOpen && !isVolumeActive && !isBrightnessActive) {
            delay(3.seconds)
            showControls = false
        }
    }

    var videoWidth by remember { mutableIntStateOf(0) }
    var videoHeight by remember { mutableIntStateOf(0) }
    var videoFps by remember { mutableFloatStateOf(0f) }
    var videoResolution by remember { mutableStateOf("SD") }

    LaunchedEffect(sharedPlayer) {
        while (true) {
            val format = sharedPlayer.videoFormat
            if (format != null) {
                videoWidth = format.width.takeIf { it != -1 } ?: 0
                videoHeight = format.height.takeIf { it != -1 } ?: 0
                videoFps = format.frameRate.takeIf { it != -1f } ?: 0f
                videoResolution = when {
                    videoHeight >= 2160 -> "4K"
                    videoHeight >= 1440 -> "2K"
                    videoHeight >= 1080 -> "FHD"
                    videoHeight >= 720 -> "HD"
                    videoHeight > 0 -> "SD"
                    else -> ""
                }
            } else {
                videoWidth = 0; videoHeight = 0; videoResolution = ""
            }
            delay(1.seconds)
        }
    }

    LaunchedEffect(currentChannel) {
        currentChannel?.let { channel ->
            val currentPlayingUrl = sharedPlayer.currentMediaItem?.mediaId
            if (currentPlayingUrl != channel.streamUrl) {
                val mediaItem = MediaItem.Builder()
                    .setUri(channel.streamUrl)
                    .setMediaId(channel.streamUrl)
                    .build()

                sharedPlayer.setMediaItem(mediaItem)
                sharedPlayer.prepare()
                sharedPlayer.playWhenReady = true
                isPlaying = true
            }
        }
    }

    BackHandler(onBack = onBackClick)

    val scope = rememberCoroutineScope()
    val swipeOffsetY = remember { Animatable(0f) }
    val zoomAnimatable = remember { Animatable(1f) }

    val transformableState = rememberTransformableState { zoomChange, _, _ ->
        scope.launch {
            val minScale = if (resizeMode == AspectRatioFrameLayout.RESIZE_MODE_ZOOM) 0.8f else 1f
            val maxScale = if (resizeMode == AspectRatioFrameLayout.RESIZE_MODE_FIT) 1.25f else 1f
            zoomAnimatable.snapTo((zoomAnimatable.value * zoomChange).coerceIn(minScale, maxScale))
        }
    }

    val isGestureActive = transformableState.isTransformInProgress ||
            kotlin.math.abs(zoomAnimatable.value - 1f) > 0.01f ||
            swipeOffsetY.value > 1f

    LaunchedEffect(transformableState.isTransformInProgress) {
        if (!transformableState.isTransformInProgress) {
            val finalZoom = zoomAnimatable.value

            if (finalZoom > 1.15f && resizeMode != AspectRatioFrameLayout.RESIZE_MODE_ZOOM) {
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                saveResizeMode(context, resizeMode)
                zoomAnimatable.snapTo(finalZoom / 1.3f)

            } else if (finalZoom < 0.85f && resizeMode != AspectRatioFrameLayout.RESIZE_MODE_FIT) {
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                saveResizeMode(context, resizeMode)
                zoomAnimatable.snapTo(finalZoom * 1.3f)
            }

            zoomAnimatable.animateTo(
                targetValue = 1f,
                animationSpec = androidx.compose.animation.core.tween(
                    durationMillis = 300,
                    easing = androidx.compose.animation.core.FastOutSlowInEasing
                )
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .transformable(state = transformableState)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    var isSwiping = false

                    val startY = down.position.y
                    val startX = down.position.x

                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val activePointers = event.changes.count { it.pressed }

                        if (activePointers > 1 || transformableState.isTransformInProgress || isSliderActive) {
                            isSwiping = false
                            scope.launch { swipeOffsetY.animateTo(0f) }
                            break
                        }

                        val change = event.changes.firstOrNull { it.pressed }
                        if (change != null) {
                            val dragDistanceY = change.position.y - startY
                            val dragDistanceX = kotlin.math.abs(change.position.x - startX)

                            if (!isSwiping && dragDistanceY > 30f && dragDistanceY > dragDistanceX) {
                                isSwiping = true
                            }

                            if (isSwiping) {
                                val targetOffset = dragDistanceY - 30f
                                scope.launch { swipeOffsetY.snapTo(targetOffset.coerceIn(0f, 250f)) }
                                change.consume()
                            }
                        }
                    } while (event.changes.any { it.pressed })

                    if (isSwiping) {
                        if (swipeOffsetY.value > 120f) {
                            onBackClick()
                        } else {
                            scope.launch { swipeOffsetY.animateTo(0f) }
                        }
                    }
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { showControls = !showControls }
            .offset { androidx.compose.ui.unit.IntOffset(0, swipeOffsetY.value.toInt()) }
            .graphicsLayer {
                val swipeScale = (1f - (swipeOffsetY.value / 600f)).coerceIn(0.85f, 1f)
                val finalScale = swipeScale * zoomAnimatable.value

                scaleX = finalScale
                scaleY = finalScale
                transformOrigin = TransformOrigin(0.5f, 0.5f)
            }
            .background(Color.Black)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = {
                PlayerView(context).apply {
                    player = sharedPlayer
                    useController = false
                    this.resizeMode = resizeMode
                }
            },
            update = { view ->
                view.resizeMode = resizeMode
            }
        )

        AnimatedVisibility(
            visible = showControls && !isGestureActive,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (isBrightnessActive) Color.Transparent else Color.Black.copy(alpha = 0.6f))
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {

                Row(
                    modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter).alpha(if (isBrightnessActive) 0f else 1f),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val activeTransfers by MediaTransferManager.activeTransfers.collectAsState()
                        val recTransfer = currentChannel?.let { activeTransfers[it.name] }?.takeIf { it.isRecording }

                        RecordButton(
                            recordingTransfer = recTransfer,
                            onClick = {
                                currentChannel?.let { ch ->
                                    if (recTransfer != null) {
                                        MediaTransferManager.stopRecording(ch.name)
                                    } else {
                                        MediaTransferManager.startRecording(context, playlistId, ch)
                                    }
                                }
                            }
                        )

                        IconButton(onClick = { showEpgDialog = true }) {
                            Icon(Icons.AutoMirrored.Filled.FormatListBulleted, contentDescription = "EPG", tint = Color.White)
                        }

                        IconButton(
                            onClick = {
                                resizeMode = when(resizeMode) {
                                    AspectRatioFrameLayout.RESIZE_MODE_FIT -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                    AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                                    else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                                }
                                saveResizeMode(context, resizeMode)
                            }
                        ) {
                            Icon(Icons.Default.AspectRatio, contentDescription = "Resize", tint = Color.White)
                        }

                        IconButton(
                            onClick = {
                                localIsFavorite = !localIsFavorite
                                onToggleFavorite()
                            }
                        ) {
                            Icon(Icons.Default.Star, contentDescription = "Favorite", tint = if (localIsFavorite) Color(0xFFFACC15) else Color.White)
                        }
                    }
                }

                Column(
                    modifier = Modifier.align(Alignment.CenterStart),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.BrightnessMedium, contentDescription = "Brightness", tint = Color.White, modifier = Modifier.size(20.dp).alpha(if (isBrightnessActive) 0f else 1f))
                    Spacer(modifier = Modifier.height(8.dp).alpha(if (isBrightnessActive) 0f else 1f))
                    Box(
                        modifier = Modifier
                            .height(160.dp)
                            .width(60.dp)
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                    isBrightnessActive = true
                                    do {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                    } while (event.changes.any { it.pressed })
                                    isBrightnessActive = false
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Slider(
                            value = brightness,
                            onValueChange = {
                                brightness = it
                                val layoutParams = activity?.window?.attributes
                                layoutParams?.screenBrightness = it
                                activity?.window?.attributes = layoutParams
                            },
                            valueRange = 0f..1f,
                            modifier = Modifier
                                .requiredWidth(160.dp)
                                .rotate(-90f),
                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color(0xFFE91E63)),
                            interactionSource = brightnessInteractionSource
                        )
                    }
                }

                Row(
                    modifier = Modifier.align(Alignment.Center).alpha(if (isBrightnessActive) 0f else 1f),
                    horizontalArrangement = Arrangement.spacedBy(32.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onPrevChannel, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.fillMaxSize())
                    }
                    IconButton(
                        onClick = {
                            if (sharedPlayer.isPlaying) sharedPlayer.pause() else sharedPlayer.play()
                            isPlaying = sharedPlayer.isPlaying
                        },
                        modifier = Modifier.size(64.dp)
                    ) {
                        Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = "Play/Pause", tint = Color.White, modifier = Modifier.fillMaxSize())
                    }
                    IconButton(onClick = onNextChannel, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.fillMaxSize())
                    }
                }

                Column(
                    modifier = Modifier.align(Alignment.CenterEnd).alpha(if (isBrightnessActive) 0f else 1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {

                    IconButton(
                        onClick = {
                            if (volume > 0f) {
                                previousVolume = volume
                                volume = 0f
                                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)
                            } else {
                                val restoreVol = if (previousVolume > 0f) previousVolume else (maxVolume / 3f)
                                volume = restoreVol
                                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, restoreVol.toInt(), 0)
                            }
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = if (volume > 0f) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = "Mute/Unmute",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .height(160.dp)
                            .width(60.dp)
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                    isVolumeActive = true
                                    do {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                    } while (event.changes.any { it.pressed })
                                    isVolumeActive = false
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Slider(
                            value = volume,
                            onValueChange = {
                                volume = it
                                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, it.toInt(), 0)
                            },
                            valueRange = 0f..maxVolume,
                            modifier = Modifier
                                .requiredWidth(160.dp)
                                .rotate(-90f),
                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color(0xFFE91E63)),
                            interactionSource = volumeInteractionSource
                        )
                    }
                }

                if (isLandscape) {

                    Row(
                        modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter).alpha(if (isBrightnessActive) 0f else 1f),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            if (!currentChannel?.logoUrl.isNullOrBlank()) {
                                SubcomposeAsyncImage(
                                    model = currentChannel.logoUrl,
                                    contentDescription = "Logo",
                                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(4.dp)),
                                    error = { Icon(Icons.Default.Tv, contentDescription = null, tint = Color.White.copy(alpha = 0.5f)) }
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                            }
                            Column {
                                Text(currentChannel?.category ?: "UNKNOWN", color = Color(0xFFE91E63), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(currentChannel?.number ?: "", color = Color.Gray, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(currentChannel?.name ?: "Unknown Channel", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            IconButton(onClick = {
                                val dialog = TrackSelectionDialogBuilder(context, "Subtitles", sharedPlayer, C.TRACK_TYPE_TEXT).setTheme(android.R.style.Theme_DeviceDefault_Dialog).setShowDisableOption(true).build()
                                isNativeDialogOpen = true
                                dialog.setOnDismissListener { isNativeDialogOpen = false }
                                dialog.show()
                            }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Default.Subtitles, contentDescription = "Subtitles", tint = Color.White)
                            }
                            IconButton(onClick = {
                                val dialog = TrackSelectionDialogBuilder(context, "Audio Track", sharedPlayer, C.TRACK_TYPE_AUDIO).setTheme(android.R.style.Theme_DeviceDefault_Dialog).build()
                                isNativeDialogOpen = true
                                dialog.setOnDismissListener { isNativeDialogOpen = false }
                                dialog.show()
                            }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Default.Audiotrack, contentDescription = "Audio Track", tint = Color.White)
                            }
                            if (videoWidth > 0 && videoHeight > 0) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(modifier = Modifier.background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(4.dp)).padding(horizontal = 8.dp, vertical = 4.dp), contentAlignment = Alignment.Center) {
                                        Text(videoResolution, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Text("${videoWidth}x${videoHeight}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    if (videoFps > 0f) {
                                        Text("${videoFps.toInt()} FPS", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }

                } else {

                    Row(
                        modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter).alpha(if (isBrightnessActive) 0f else 1f),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            if (!currentChannel?.logoUrl.isNullOrBlank()) {
                                SubcomposeAsyncImage(
                                    model = currentChannel.logoUrl,
                                    contentDescription = "Logo",
                                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(4.dp)),
                                    error = { Icon(Icons.Default.Tv, contentDescription = null, tint = Color.White.copy(alpha = 0.5f)) }
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                            }

                            Column {
                                Text(currentChannel?.category ?: "UNKNOWN", color = Color(0xFFE91E63), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(currentChannel?.number ?: "", color = Color.Gray, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(currentChannel?.name ?: "Unknown Channel", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(horizontalAlignment = Alignment.End) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                IconButton(onClick = {
                                    val dialog = TrackSelectionDialogBuilder(context, "Subtitles", sharedPlayer, C.TRACK_TYPE_TEXT).setTheme(android.R.style.Theme_DeviceDefault_Dialog).setShowDisableOption(true).build()
                                    isNativeDialogOpen = true
                                    dialog.setOnDismissListener { isNativeDialogOpen = false }
                                    dialog.show()
                                }, modifier = Modifier.size(36.dp)) {
                                    Icon(Icons.Default.Subtitles, contentDescription = "Subtitles", tint = Color.White)
                                }
                                IconButton(onClick = {
                                    val dialog = TrackSelectionDialogBuilder(context, "Audio Track", sharedPlayer, C.TRACK_TYPE_AUDIO).setTheme(android.R.style.Theme_DeviceDefault_Dialog).build()
                                    isNativeDialogOpen = true
                                    dialog.setOnDismissListener { isNativeDialogOpen = false }
                                    dialog.show()
                                }, modifier = Modifier.size(36.dp)) {
                                    Icon(Icons.Default.Audiotrack, contentDescription = "Audio Track", tint = Color.White)
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            if (videoWidth > 0 && videoHeight > 0) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(modifier = Modifier.background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(4.dp)).padding(horizontal = 8.dp, vertical = 4.dp), contentAlignment = Alignment.Center) {
                                        Text(videoResolution, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Text("${videoWidth}x${videoHeight}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    if (videoFps > 0f) {
                                        Text("${videoFps.toInt()} FPS", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEpgDialog) {
        Dialog(onDismissRequest = { showEpgDialog = false }) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF1E1E2A)
            ) {
                Column(modifier = Modifier.padding(12.dp).fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Program Guide", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(currentChannel?.name ?: "Unknown Channel", color = Color(0xFFE91E63), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        }
                        IconButton(onClick = { showEpgDialog = false }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.Gray, modifier = Modifier.size(18.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Box(
                        modifier = Modifier.fillMaxWidth().height(350.dp).background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isEpgLoading) {
                            CircularProgressIndicator(color = Color(0xFFE91E63), modifier = Modifier.size(24.dp))
                        } else if (epgList.isEmpty()) {
                            Text("No EPG data currently available.", color = Color.Gray, fontSize = 10.sp)
                        } else {
                            LazyColumn(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                                items(epgList) { prog ->
                                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                                        Text("${prog.start}\n${prog.end}", color = Color(0xFFFACC15), fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(36.dp), lineHeight = 12.sp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(prog.title, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            if (prog.description.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(prog.description, color = Color.Gray, fontSize = 9.sp, lineHeight = 11.sp)
                                            }
                                        }
                                    }
                                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.05f)))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- DIALOG COMPONENTS ---

@Composable
fun AddPlaylistDialog(initialPlaylist: Playlist?, onDismiss: () -> Unit, onSave: (Playlist) -> Unit) {
    val initialTab = if (initialPlaylist?.type == "M3U") 1 else 0
    var selectedTab by remember { mutableIntStateOf(initialTab) }
    var name by remember { mutableStateOf(initialPlaylist?.name ?: "") }
    var url by remember { mutableStateOf(initialPlaylist?.url ?: "") }
    var username by remember { mutableStateOf(initialPlaylist?.username ?: "") }
    var password by remember { mutableStateOf(initialPlaylist?.password ?: "") }

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val dialogWidth = if (isLandscape) 0.6f else 0.9f

        Card(modifier = Modifier.fillMaxWidth(dialogWidth), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF1E2330))) {
            Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
                Text(if (initialPlaylist == null) "ADD PLAYLIST" else "EDIT PLAYLIST", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    TabButton("XTREAM-CODES-API", isActive = selectedTab == 0, modifier = Modifier.weight(1f)) { selectedTab = 0 }
                    TabButton("ADD M3U URL", isActive = selectedTab == 1, modifier = Modifier.weight(1f)) { selectedTab = 1 }
                }
                Spacer(modifier = Modifier.height(12.dp))

                if (selectedTab == 0) {
                    if (isLandscape) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            DarkTextField(value = name, label = "Playlist Name", placeholder = "name", modifier = Modifier.weight(1f), onValueChange = { name = it })
                            DarkTextField(value = url, label = "URL + Port", placeholder = "http://server:8080", modifier = Modifier.weight(1f), onValueChange = { url = it })
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            DarkTextField(value = username, label = "Username", placeholder = "Username", modifier = Modifier.weight(1f), onValueChange = { username = it })
                            DarkTextField(value = password, label = "Password", placeholder = "Password", modifier = Modifier.weight(1f), onValueChange = { password = it })
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            DarkTextField(value = name, label = "Playlist Name", placeholder = "name", modifier = Modifier.fillMaxWidth(), onValueChange = { name = it })
                            DarkTextField(value = url, label = "URL + Port", placeholder = "http://server:8080", modifier = Modifier.fillMaxWidth(), onValueChange = { url = it })
                            DarkTextField(value = username, label = "Username", placeholder = "Username", modifier = Modifier.fillMaxWidth(), onValueChange = { username = it })
                            DarkTextField(value = password, label = "Password", placeholder = "Password", modifier = Modifier.fillMaxWidth(), onValueChange = { password = it })
                        }
                    }
                } else {
                    if (isLandscape) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            DarkTextField(value = name, label = "Playlist Name", placeholder = "name", modifier = Modifier.weight(1f), onValueChange = { name = it })
                            DarkTextField(value = url, label = "Enter M3U", placeholder = "http://server/playlist.m3u", modifier = Modifier.weight(1f), onValueChange = { url = it })
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            DarkTextField(value = name, label = "Playlist Name", placeholder = "name", modifier = Modifier.fillMaxWidth(), onValueChange = { name = it })
                            DarkTextField(value = url, label = "Enter M3U", placeholder = "http://server/playlist.m3u", modifier = Modifier.fillMaxWidth(), onValueChange = { url = it })
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Button(
                        onClick = {
                            if (name.isNotBlank() && url.isNotBlank()) {
                                val playlistId = initialPlaylist?.id ?: UUID.randomUUID().toString()

                                if (selectedTab == 0) {
                                    onSave(Playlist(playlistId, name, "XTREAM", url, username, password))
                                } else {
                                    val smartPlaylist = attemptXtreamExtraction(name, url, playlistId)

                                    if (smartPlaylist != null) {
                                        onSave(smartPlaylist)
                                    } else {
                                        onSave(Playlist(playlistId, name, "M3U", url, "", ""))
                                    }
                                }
                            }
                        },
                        modifier = Modifier.weight(1f).height(40.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE91E63))
                    ) {
                        Text("SAVE PLAYLIST", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }

                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(40.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF333A47))
                    ) {
                        Text("CANCEL", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun TabButton(text: String, isActive: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier = modifier.clickable { onClick() }.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = text, color = if (isActive) Color.White else Color.Gray, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        Spacer(modifier = Modifier.height(6.dp))
        Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(if (isActive) Color(0xFFFACC15) else Color.Transparent))
    }
}

@Composable
fun DarkTextField(
    value: String,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    onValueChange: (String) -> Unit
) {
    Column(modifier = modifier.padding(bottom = 8.dp)) {
        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, color = Color.Gray, fontSize = 12.sp) },
            singleLine = true,

            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF5A6270),
                unfocusedBorderColor = Color(0xFF333A47),
                focusedContainerColor = Color(0xFF161A23),
                unfocusedContainerColor = Color(0xFF161A23),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            )
        )
    }
}

@Composable
fun CreditsDialog(onDismiss: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFF1E1E2A)) {
            Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {

                Box(modifier = Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                    Image(
                        painter = painterResource(id = R.drawable.simple1024),
                        contentDescription = "App Logo",
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text("SimpleIPTV", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)

                Spacer(modifier = Modifier.height(16.dp))
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.1f)))
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "This app is strictly a media player. It does not provide, include, or sell any playlists or streams.",
                    color = Color.Gray.copy(alpha = 0.8f),
                    fontSize = 10.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    lineHeight = 14.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "SimpleIPTV is free and open-source.",
                    color = Color(0xFFE91E63).copy(alpha = 0.9f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    lineHeight = 14.sp
                )

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = { uriHandler.openUri("https://github.com/mikailakar/SimpleIPTV") },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.05f)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().height(40.dp)
                ) {
                    Icon(Icons.Default.Code, contentDescription = "GitHub", tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("View Source Code", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Close",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Gray,
                    modifier = Modifier.clickable { onDismiss() }.padding(8.dp)
                )
            }
        }
    }
}

@Composable
fun PlaylistSelectionDialog(title: String, playlists: List<Playlist>, onDismiss: () -> Unit, onSelect: (Playlist) -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFF1E1E2A)) {
            Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                    items(playlists) { playlist ->
                        Text(
                            text = playlist.name,
                            color = Color.White,
                            fontSize = 12.sp,
                            modifier = Modifier.fillMaxWidth().clickable { onSelect(playlist) }.padding(vertical = 12.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Text("Cancel", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE91E63), modifier = Modifier.clickable { onDismiss() }.padding(4.dp))
                }
            }
        }
    }
}

@Composable
fun PlaylistMultiSelectionDialog(title: String, playlists: List<Playlist>, confirmText: String, onDismiss: () -> Unit, onConfirm: (List<Playlist>) -> Unit) {
    var selectedItems by remember { mutableStateOf(setOf<Playlist>()) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFF1E1E2A)) {
            Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                    items(playlists) { playlist ->
                        val isSelected = selectedItems.contains(playlist)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable {
                                selectedItems = if (isSelected) selectedItems - playlist else selectedItems + playlist
                            }.padding(vertical = 8.dp)
                        ) {
                            Checkbox(
                                checked = isSelected, 
                                onCheckedChange = { checked ->
                                    selectedItems = if (checked) selectedItems + playlist else selectedItems - playlist
                                },
                                colors = CheckboxDefaults.colors(checkedColor = Color(0xFFE91E63), uncheckedColor = Color.Gray)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = playlist.name, color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Text("Cancel", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Gray, modifier = Modifier.clickable { onDismiss() }.padding(8.dp))
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(confirmText, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE91E63), modifier = Modifier.clickable { onConfirm(selectedItems.toList()) }.padding(8.dp))
                }
            }
        }
    }
}

@Composable
fun DashboardSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var playlists by remember { mutableStateOf(loadPlaylists(context)) }
    LaunchedEffect(playlists) { savePlaylists(context, playlists) }

    var showCreditsDialog by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showEditSelectionDialog by remember { mutableStateOf(false) }
    var showRemoveSelectionDialog by remember { mutableStateOf(false) }
    var showReorderDialog by remember { mutableStateOf(false) }
    var showSaveSelectionDialog by remember { mutableStateOf(false) }
    var editingPlaylist by remember { mutableStateOf<Playlist?>(null) }
    var pendingLoadPlaylists by remember { mutableStateOf<List<Pair<Playlist, JSONObject>>?>(null) }
    var bgColorSetting by remember { mutableStateOf(getSetting(context, "BG_COLOR", "DARK")) }
    var hideAdultContent by remember { mutableStateOf(getSetting(context, "HIDE_ADULT_CONTENT", "true").toBoolean()) }
    
    val loadLauncher = rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            try {
                context.contentResolver.openInputStream(it)?.use { inputStream ->
                    val jsonString = inputStream.bufferedReader().use { reader -> reader.readText() }
                    val jsonArray = JSONArray(jsonString)
                    val loaded = mutableListOf<Pair<Playlist, JSONObject>>()
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        val playlistId = UUID.randomUUID().toString()
                        val playlist = Playlist(
                            id = playlistId,
                            name = obj.getString("name"),
                            type = obj.getString("type"),
                            url = obj.getString("url"),
                            username = obj.optString("username", ""),
                            password = obj.optString("password", "")
                        )
                        loaded.add(playlist to obj)
                    }
                    pendingLoadPlaylists = loaded
                }
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(context, "Failed to load playlists", Toast.LENGTH_SHORT).show()
            }
        }
    }

    var playlistsToSave by remember { mutableStateOf<List<Playlist>>(emptyList()) }
    val saveLauncher = rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let {
            try {
                context.contentResolver.openOutputStream(it)?.use { outputStream ->
                    val jsonArray = JSONArray()
                    playlistsToSave.forEach { playlist ->
                        val obj = JSONObject()
                        obj.put("name", playlist.name)
                        obj.put("type", playlist.type)
                        obj.put("url", playlist.url)
                        obj.put("username", playlist.username)
                        obj.put("password", playlist.password)
                        
                        val prefs = context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE)
                        obj.put("lastCategory", prefs.getString("LAST_CAT_${playlist.id}", "ALL"))
                        obj.put("lastChannel", prefs.getString("LAST_CHAN_${playlist.id}", null) ?: JSONObject.NULL)
                        
                        
                        obj.put("catSort", getPlaylistSetting(context, playlist.id, "CAT_SORT", "DEFAULT"))
                        obj.put("chanSort", getPlaylistSetting(context, playlist.id, "CHAN_SORT", "DEFAULT"))
                        
                        val customCatOrderList = getCustomCategoryOrder(context, playlist.id)
                        val customCatOrderArray = JSONArray()
                        customCatOrderList.forEach { item -> customCatOrderArray.put(item) }
                        obj.put("customCatOrder", customCatOrderArray)
                        
                        val hiddenCatsSet = getHiddenCategories(context, playlist.id)
                        val hiddenCatsArray = JSONArray()
                        hiddenCatsSet.forEach { item -> hiddenCatsArray.put(item) }
                        obj.put("hiddenCats", hiddenCatsArray)
                        
                        obj.put("updateInterval", getUpdateInterval(context, playlist.id))
                        
                        val favs = loadFavorites(context, playlist.id)
                        val favsArray = JSONArray()
                        favs.forEach { fav -> favsArray.put(fav) }
                        obj.put("favorites", favsArray)
                        
                        jsonArray.put(obj)
                    }
                    outputStream.write(jsonArray.toString(4).toByteArray())
                    Toast.makeText(context, "Saved ${playlistsToSave.size} playlists", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(context, "Failed to save playlists", Toast.LENGTH_SHORT).show()
            }
        }
    }

    BackHandler(onBack = onBack)
    val rootBgColor = if (bgColorSetting == "BLACK") Color.Black else Color(0xFF070B14)

    Column(
        modifier = Modifier.fillMaxSize().background(rootBgColor).verticalScroll(rememberScrollState()).padding(20.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(28.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White, modifier = Modifier.size(16.dp))
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text("Dashboard Settings", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(16.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth().clickable { editingPlaylist = null; showAddDialog = true }.padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Add Playlist", color = Color.White, fontSize = 12.sp)
            Icon(Icons.Default.Add, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(16.dp))
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.1f)))

        Row(
            modifier = Modifier.fillMaxWidth().clickable { showEditSelectionDialog = true }.padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Edit Playlist", color = Color.White, fontSize = 12.sp)
            Icon(Icons.Default.Edit, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(16.dp))
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.1f)))

        Row(
            modifier = Modifier.fillMaxWidth().clickable { showReorderDialog = true }.padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Reorder Playlists", color = Color.White, fontSize = 12.sp)
            Text("EDIT", color = Color.Gray, fontSize = 10.sp)
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.1f)))
        
        Row(
            modifier = Modifier.fillMaxWidth().clickable { showRemoveSelectionDialog = true }.padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Remove Playlists", color = Color.White, fontSize = 12.sp)
            Icon(Icons.Default.Delete, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(16.dp))
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.1f)))
        
        Row(
            modifier = Modifier.fillMaxWidth().clickable { showSaveSelectionDialog = true }.padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Save Playlists", color = Color.White, fontSize = 12.sp)
            Icon(Icons.Default.Save, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(16.dp))
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.1f)))
        
        Row(
            modifier = Modifier.fillMaxWidth().clickable { loadLauncher.launch(arrayOf("application/json", "*/*")) }.padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Load Playlists", color = Color.White, fontSize = 12.sp)
            Icon(Icons.Default.ArrowUpward, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(16.dp))
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.1f)))

        SettingRow("Background Color", currentLabel = bgColorSetting, options = listOf("DARK" to "DARK", "BLACK" to "BLACK")) { color ->
            bgColorSetting = color as String
            saveSetting(context, "BG_COLOR", color)
        }
        
        ToggleRow("Hide Adult Content", hideAdultContent) { checked ->
            hideAdultContent = checked
            saveSetting(context, "HIDE_ADULT_CONTENT", checked.toString())
        }
        
        Row(
            modifier = Modifier.fillMaxWidth().clickable { showCreditsDialog = true }.padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Credits", color = Color.White, fontSize = 12.sp)
            Icon(Icons.Default.Code, contentDescription = "Credits", tint = Color.Gray, modifier = Modifier.size(16.dp))
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.1f)))
    }
    
    if (showAddDialog) {
        AddPlaylistDialog(
            initialPlaylist = editingPlaylist,
            onDismiss = { showAddDialog = false; editingPlaylist = null },
            onSave = { savedPlaylist ->
                if (editingPlaylist != null) {
                    clearPlaylistCache(context, savedPlaylist.id)
                }
                playlists = if (editingPlaylist == null) playlists + savedPlaylist else playlists.map { if (it.id == savedPlaylist.id) savedPlaylist else it }
                showAddDialog = false; editingPlaylist = null
            }
        )
    }
    
    if (showEditSelectionDialog) {
        PlaylistSelectionDialog(title = "Select Playlist to Edit", playlists = playlists, onDismiss = { showEditSelectionDialog = false }) { selected ->
            editingPlaylist = selected
            showEditSelectionDialog = false
            showAddDialog = true
        }
    }
    
    if (showRemoveSelectionDialog) {
        PlaylistMultiSelectionDialog(title = "Select Playlists to Remove", playlists = playlists, confirmText = "Remove", onDismiss = { showRemoveSelectionDialog = false }) { selected ->
            playlists = playlists.filter { it !in selected }
            showRemoveSelectionDialog = false
        }
    }
    
    if (showSaveSelectionDialog) {
        PlaylistMultiSelectionDialog(title = "Select Playlists to Save", playlists = playlists, confirmText = "Save", onDismiss = { showSaveSelectionDialog = false }) { selected ->
            playlistsToSave = selected
            showSaveSelectionDialog = false
            saveLauncher.launch("playlists.json")
        }
    }
    
    if (showReorderDialog) {
        ReorderDialog(title = "Reorder Playlists", items = playlists, itemLabel = { it.name }, onDismiss = { showReorderDialog = false }) { newOrder ->
            playlists = newOrder
            showReorderDialog = false
        }
    }

    if (showCreditsDialog) {
        CreditsDialog(onDismiss = { showCreditsDialog = false })
    }

    if (pendingLoadPlaylists != null) {
        PlaylistMultiSelectionDialog(
            title = "Select Playlists to Load",
            playlists = pendingLoadPlaylists!!.map { it.first },
            confirmText = "Load",
            onDismiss = { pendingLoadPlaylists = null }
        ) { selectedPlaylists ->
            val existingIds = playlists.map { p -> p.id }.toMutableSet()
            val newPlaylists = mutableListOf<Playlist>()
            
            selectedPlaylists.forEach { selected ->
                val pair = pendingLoadPlaylists!!.find { it.first.id == selected.id }
                if (pair != null) {
                    val obj = pair.second
                    var playlistId = selected.id
                    if (existingIds.contains(playlistId)) {
                        playlistId = UUID.randomUUID().toString()
                    }
                    existingIds.add(playlistId)
                    
                    val newPlaylist = selected.copy(id = playlistId)
                    newPlaylists.add(newPlaylist)
                    
                    if (obj.has("lastCategory")) {
                        context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE).edit {
                            putString("LAST_CAT_$playlistId", obj.getString("lastCategory"))
                        }
                    }
                    if (obj.has("lastChannel") && !obj.isNull("lastChannel")) {
                        context.getSharedPreferences("IPTV_PREFS", Context.MODE_PRIVATE).edit {
                            putString("LAST_CHAN_$playlistId", obj.getString("lastChannel"))
                        }
                    }
                    if (obj.has("favorites")) {
                        val favsArray = obj.getJSONArray("favorites")
                        val favsList = mutableListOf<String>()
                        for (j in 0 until favsArray.length()) {
                            favsList.add(favsArray.getString(j))
                        }
                        saveFavorites(context, playlistId, favsList)
                    }

                    if (obj.has("catSort")) {
                        savePlaylistSetting(context, playlistId, "CAT_SORT", obj.getString("catSort"))
                    }
                    if (obj.has("chanSort")) {
                        savePlaylistSetting(context, playlistId, "CHAN_SORT", obj.getString("chanSort"))
                    }
                    if (obj.has("customCatOrder")) {
                        val arr = obj.getJSONArray("customCatOrder")
                        val lst = mutableListOf<String>()
                        for (j in 0 until arr.length()) lst.add(arr.getString(j))
                        saveCustomCategoryOrder(context, playlistId, lst)
                    }
                    if (obj.has("hiddenCats")) {
                        val arr = obj.getJSONArray("hiddenCats")
                        val set = mutableSetOf<String>()
                        for (j in 0 until arr.length()) set.add(arr.getString(j))
                        saveHiddenCategories(context, playlistId, set)
                    }
                    if (obj.has("updateInterval")) {
                        saveUpdateInterval(context, playlistId, obj.getLong("updateInterval"))
                    }
                }
            }
            
            playlists = playlists + newPlaylists
            Toast.makeText(context, "Loaded ${newPlaylists.size} playlists", Toast.LENGTH_SHORT).show()
            pendingLoadPlaylists = null
        }
    }
}
    @Composable
    fun <T> ReorderDialog(
        title: String,
        items: List<T>,
        itemLabel: (T) -> String,
        defaultItems: List<T>? = null,
        onDismiss: () -> Unit,
        onSave: (List<T>) -> Unit
    ) {
        var currentList by remember(items) { mutableStateOf(items) }
        var selectedItems by remember { mutableStateOf(setOf<T>()) }

        val listState = rememberLazyListState()
        val coroutineScope = rememberCoroutineScope()

        fun scrollToSelection() {
            coroutineScope.launch {
                val firstSelectedIndex = currentList.indexOfFirst { it in selectedItems }
                if (firstSelectedIndex != -1) {
                    listState.animateScrollToItem((firstSelectedIndex - 2).coerceAtLeast(0))
                }
            }
        }

        fun moveSelectedUp() {
            val indices = currentList.mapIndexedNotNull { i, item -> if (item in selectedItems) i else null }
            if (indices.isNotEmpty() && indices.first() > 0) {
                val newList = currentList.toMutableList()
                for (i in indices) Collections.swap(newList, i, i - 1)
                currentList = newList
                scrollToSelection()
            }
        }

        fun moveSelectedDown() {
            val indices = currentList.mapIndexedNotNull { i, item -> if (item in selectedItems) i else null }
            if (indices.isNotEmpty() && indices.last() < currentList.size - 1) {
                val newList = currentList.toMutableList()
                for (i in indices.reversed()) Collections.swap(newList, i, i + 1)
                currentList = newList
                scrollToSelection()
            }
        }

        fun moveSelectedTop() {
            val sel = currentList.filter { it in selectedItems }
            val unsel = currentList.filter { it !in selectedItems }
            currentList = sel + unsel
            scrollToSelection()
        }

        fun moveSelectedBottom() {
            val sel = currentList.filter { it in selectedItems }
            val unsel = currentList.filter { it !in selectedItems }
            currentList = unsel + sel
            scrollToSelection()
        }

        val targetIndices = currentList.mapIndexedNotNull { i, t -> if (t in selectedItems) i else null }
        val canMoveUp = targetIndices.isNotEmpty() && targetIndices.first() > 0
        val canMoveDown = targetIndices.isNotEmpty() && targetIndices.last() < currentList.size - 1

        Dialog(onDismissRequest = onDismiss) {
            Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFF1E1E2A)) {
                Column(modifier = Modifier.padding(16.dp)) {

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)

                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (defaultItems != null) {
                                Text(
                                    "Default",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF38BDF8),
                                    modifier = Modifier.clickable {
                                        currentList = defaultItems
                                        selectedItems = emptySet()
                                        coroutineScope.launch { listState.scrollToItem(0) }
                                    }.padding(4.dp)
                                )
                            }
                            Text(
                                "Cancel",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Gray,
                                modifier = Modifier.clickable { onDismiss() }.padding(4.dp)
                            )
                            Text(
                                "Save",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFE91E63),
                                modifier = Modifier.clickable { onSave(currentList); onDismiss() }.padding(4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(8.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            IconButton(
                                onClick = { moveSelectedTop() },
                                enabled = canMoveUp,
                                modifier = Modifier.size(32.dp)
                            ) { Icon(Icons.Default.VerticalAlignTop, null, tint = if (canMoveUp) Color.White else Color.White.copy(alpha = 0.2f), modifier = Modifier.size(18.dp)) }

                            IconButton(
                                onClick = { moveSelectedUp() },
                                enabled = canMoveUp,
                                modifier = Modifier.size(32.dp)
                            ) { Icon(Icons.Default.KeyboardArrowUp, null, tint = if (canMoveUp) Color.White else Color.White.copy(alpha = 0.2f), modifier = Modifier.size(18.dp)) }

                            IconButton(
                                onClick = { moveSelectedDown() },
                                enabled = canMoveDown,
                                modifier = Modifier.size(32.dp)
                            ) { Icon(Icons.Default.KeyboardArrowDown, null, tint = if (canMoveDown) Color.White else Color.White.copy(alpha = 0.2f), modifier = Modifier.size(18.dp)) }

                            IconButton(
                                onClick = { moveSelectedBottom() },
                                enabled = canMoveDown,
                                modifier = Modifier.size(32.dp)
                            ) { Icon(Icons.Default.VerticalAlignBottom, null, tint = if (canMoveDown) Color.White else Color.White.copy(alpha = 0.2f), modifier = Modifier.size(18.dp)) }
                        }

                        if (selectedItems.isNotEmpty()) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 4.dp)) {
                                Text("${selectedItems.size} selected", fontSize = 10.sp, color = Color(0xFFFACC15))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "CLEAR",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White.copy(alpha = 0.6f),
                                    modifier = Modifier.clickable { selectedItems = emptySet() }.padding(4.dp)
                                )
                            }
                        } else {
                            Text("Select to move", fontSize = 10.sp, color = Color.Gray, modifier = Modifier.padding(end = 8.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    LazyColumn(state = listState, modifier = Modifier.heightIn(max = 350.dp)) {
                        items(currentList.size, key = { index ->
                            val itm = currentList[index]
                            itemLabel(itm).ifEmpty { index.toString() }
                        }) { index ->
                            val item = currentList[index]
                            val isSelected = item in selectedItems

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedItems = if (isSelected) selectedItems - item else selectedItems + item
                                    }
                                    .background(if (isSelected) Color.White.copy(alpha = 0.08f) else Color.Transparent)
                                    .padding(vertical = 8.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = null,
                                    colors = CheckboxDefaults.colors(checkedColor = Color(0xFFE91E63), uncheckedColor = Color.Gray),
                                    modifier = Modifier.scale(0.8f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(itemLabel(item), fontSize = 12.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }