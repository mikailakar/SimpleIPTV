package com.micka.simpleiptv

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SeriesScreen(
    playlist: Playlist,
    seriesList: List<SeriesItem>,
    isLoading: Boolean,
    errorMessage: String?,
    hideAdultContent: Boolean,
    onTabSelected: (String) -> Unit,
    onBackToPlaylists: () -> Unit,
    onSettingsClick: () -> Unit,
    onExitApp: () -> Unit = {},
    onDownloadsClick: () -> Unit = {},
    onSeriesClick: (SeriesItem) -> Unit,
    onRetry: () -> Unit,
    gridState: LazyGridState = rememberLazyGridState(),
    selectedCategory: String = "ALL",
    onSelectedCategoryChange: (String) -> Unit = {},
    seriesSearchQuery: String = "",
    onSeriesSearchQueryChange: (String) -> Unit = {},
    sortMode: String = "DEFAULT",
    onSortModeChange: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val bgColorSetting = getSetting(context, "BG_COLOR", "DARK")
    val rootBgColor = if (bgColorSetting == "BLACK") Color.Black else Color(0xFF070B14)

    val activeTransfers by MediaTransferManager.activeTransfers.collectAsState()
    val offlineLibrary by MediaTransferManager.offlineLibrary.collectAsState()
    val activeRecording = activeTransfers.values.firstOrNull { it.isRecording }

    val offlineEpisodesByKey = remember(offlineLibrary) {
        offlineLibrary.filter { it.type == "EPISODE" }.associateBy { it.sourceKey }
    }
    val downloadedSeriesNames = remember(offlineLibrary) {
        offlineLibrary.filter { it.type == "EPISODE" }
            .map { it.subtitle.substringBefore(" • ") }
            .toSet()
    }

    var favoriteIds by remember(playlist.id) { mutableStateOf(loadSeriesFavorites(context, playlist.id)) }
    var continueWatchingIds by remember(playlist.id) { mutableStateOf(loadContinueWatchingSeries(context)) }
    LaunchedEffect(playlist.id) {
        favoriteIds = loadSeriesFavorites(context, playlist.id)
        continueWatchingIds = loadContinueWatchingSeries(context)
    }
    val safeSeries = remember(seriesList, hideAdultContent) {
        if (hideAdultContent) seriesList.filter { !isAdultContent(it.category, it.name) } else seriesList
    }
    val continueWatchingSet = remember(safeSeries, continueWatchingIds) {
        val result = continueWatchingIds.toMutableSet()
        safeSeries.forEach { s ->
            if (!result.contains(s.seriesId) && getSeriesLastSeason(context, s.seriesId) != null) {
                result.add(s.seriesId)
            }
        }
        result.toSet()
    }

    val categories = remember(safeSeries) {
        val base = safeSeries.map { it.category }.distinct()
        val sorted = base.filter { !isUncategorized(it) } + base.filter { isUncategorized(it) }
        listOf("ALL", "FAVORITES", "DOWNLOADED", "CONTINUE WATCHING") + sorted
    }

    var categorySearchQuery by remember { mutableStateOf("") }
    var showSortMenu by remember { mutableStateOf(false) }
    var isShowingCategories by remember { mutableStateOf(false) }

    val filteredCategories = remember(categories, categorySearchQuery) {
        if (categorySearchQuery.isBlank()) categories
        else categories.filter { it.contains(categorySearchQuery, ignoreCase = true) }
    }

    val filteredSeries = remember(safeSeries, selectedCategory, seriesSearchQuery, favoriteIds, downloadedSeriesNames, continueWatchingSet, continueWatchingIds, sortMode) {
        val base = when (selectedCategory) {
            "ALL" -> safeSeries
            "FAVORITES" -> safeSeries.filter { favoriteIds.contains(it.seriesId) }
            "DOWNLOADED" -> safeSeries.filter { downloadedSeriesNames.contains(it.name) }
            "CONTINUE WATCHING" -> {
                val orderMap = continueWatchingIds.withIndex().associate { (idx, id) -> id to idx }
                safeSeries.filter { continueWatchingSet.contains(it.seriesId) }
                    .sortedBy { orderMap[it.seriesId] ?: Int.MAX_VALUE }
            }
            else -> safeSeries.filter { it.category == selectedCategory }
        }
        val searched = if (seriesSearchQuery.isBlank()) base
        else base.filter { it.name.contains(seriesSearchQuery, ignoreCase = true) }

        when (sortMode) {
            "A-Z" -> searched.sortedBy { it.name.lowercase() }
            "Z-A" -> searched.sortedByDescending { it.name.lowercase() }
            "RECENT" -> searched.sortedByDescending { it.lastModified }
            "RATING" -> searched.sortedByDescending { it.rating.toFloatOrNull() ?: 0f }
            else -> searched
        }
    }

    BackHandler(onBack = onBackToPlaylists)

    Box(modifier = Modifier.fillMaxSize().background(rootBgColor)) {
        Column(modifier = Modifier.fillMaxSize().padding(vertical = 4.dp)) {
            PlaylistTopHeader(
                activeTab = "SERIES",
                onTabSelected = onTabSelected,
                onBackToPlaylists = onBackToPlaylists,
                onSettingsClick = onSettingsClick,
                onExitApp = onExitApp,
                activeRecording = activeRecording,
                onStopRecordingClick = { activeRecording?.let { MediaTransferManager.stopRecording(it.sourceKey) } },
                onDownloadsClick = onDownloadsClick,
                hasActiveDownload = activeTransfers.values.any { !it.isRecording && it.playlistId == playlist.id }
            )

            Spacer(modifier = Modifier.height(4.dp))

            when {
                isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = Color(0xFFE91E63))
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Loading series...", color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
                errorMessage != null && safeSeries.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(40.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(errorMessage, color = Color.Gray, fontSize = 12.sp, textAlign = TextAlign.Center)
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = onRetry,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE91E63))
                            ) {
                                Text("Retry", color = Color.White, fontSize = 12.sp)
                            }
                        }
                    }
                }
                safeSeries.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(44.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                if (playlist.type == "M3U") "Series catalogs require an Xtream Codes playlist."
                                else "No series available in this playlist.",
                                color = Color.Gray,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                isLandscape -> {
                    Row(modifier = Modifier.fillMaxSize()) {
                        Column(modifier = Modifier.weight(0.22f).fillMaxHeight()) {
                            Box(modifier = Modifier.padding(horizontal = 8.dp)) {
                                DarkSearchField(categorySearchQuery, "Search Category") { categorySearchQuery = it }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            LazyColumn(modifier = Modifier.fillMaxSize()) {
                                items(filteredCategories) { cat ->
                                    val isSelected = selectedCategory == cat
                                    val count = when (cat) {
                                        "ALL" -> safeSeries.size
                                        "FAVORITES" -> safeSeries.count { favoriteIds.contains(it.seriesId) }
                                        "DOWNLOADED" -> safeSeries.count { downloadedSeriesNames.contains(it.name) }
                                        "CONTINUE WATCHING" -> safeSeries.count { continueWatchingSet.contains(it.seriesId) }
                                        else -> safeSeries.count { it.category == cat }
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onSelectedCategoryChange(cat) }
                                            .background(if (isSelected) Color.White.copy(alpha = 0.1f) else Color.Transparent)
                                            .padding(vertical = 5.dp, horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (cat == "FAVORITES") {
                                            Icon(Icons.Default.Star, null, tint = Color(0xFFFACC15), modifier = Modifier.size(10.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                        } else if (cat == "DOWNLOADED") {
                                            Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF4ADE80), modifier = Modifier.size(10.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                        } else if (cat == "CONTINUE WATCHING") {
                                            Icon(Icons.Default.History, null, tint = Color(0xFFE91E63), modifier = Modifier.size(10.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                        }
                                        Text(
                                            text = cat,
                                            color = if (isSelected) Color.White else Color.Gray,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                            lineHeight = 10.sp
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(count.toString(), color = Color.Gray, fontSize = 8.sp)
                                    }
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(0.78f).fillMaxHeight().padding(end = 8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    DarkSearchField(seriesSearchQuery, "Search Series") { onSeriesSearchQueryChange(it) }
                                }
                                Box {
                                    Row(
                                        modifier = Modifier
                                            .height(26.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.White.copy(alpha = 0.08f))
                                            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                                            .clickable { showSortMenu = true }
                                            .padding(horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Sort, null, tint = Color.White, modifier = Modifier.size(12.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(sortMode, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    DropdownMenu(
                                        expanded = showSortMenu,
                                        onDismissRequest = { showSortMenu = false },
                                        modifier = Modifier.background(Color(0xFF1E2330))
                                    ) {
                                        listOf("DEFAULT", "A-Z", "Z-A", "RECENT", "RATING").forEach { opt ->
                                            DropdownMenuItem(
                                                text = { Text(opt, color = if (sortMode == opt) Color(0xFFE91E63) else Color.White, fontSize = 11.sp) },
                                                onClick = { onSortModeChange(opt); showSortMenu = false }
                                            )
                                        }
                                    }
                                }
                            }

                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 100.dp),
                                state = gridState,
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 12.dp)
                            ) {
                                items(filteredSeries, key = { it.seriesId }) { series ->
                                    MediaPosterCard(
                                        title = series.name,
                                        posterUrl = series.coverUrl,
                                        rating = series.rating,
                                        isFavorite = favoriteIds.contains(series.seriesId),
                                        isDownloaded = downloadedSeriesNames.contains(series.name),
                                        activeTransfer = null,
                                        fallbackIcon = Icons.Default.VideoLibrary,
                                        onClick = { onSeriesClick(series) }
                                    )
                                }
                            }
                        }
                    }
                }
                else -> {
                    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                                .clickable { isShowingCategories = !isShowingCategories }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (isShowingCategories) Icons.AutoMirrored.Filled.ArrowBack else Icons.Default.Menu,
                                contentDescription = "Categories",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (isShowingCategories) "Select Category" else selectedCategory,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        if (isShowingCategories) {
                            DarkSearchField(categorySearchQuery, "Search Category") { categorySearchQuery = it }
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyColumn(modifier = Modifier.fillMaxSize()) {
                                items(filteredCategories) { cat ->
                                    val isSelected = selectedCategory == cat
                                    val count = when (cat) {
                                        "ALL" -> safeSeries.size
                                        "FAVORITES" -> safeSeries.count { favoriteIds.contains(it.seriesId) }
                                        "DOWNLOADED" -> safeSeries.count { downloadedSeriesNames.contains(it.name) }
                                        "CONTINUE WATCHING" -> safeSeries.count { continueWatchingSet.contains(it.seriesId) }
                                        else -> safeSeries.count { it.category == cat }
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onSelectedCategoryChange(cat); isShowingCategories = false }
                                            .background(if (isSelected) Color.White.copy(alpha = 0.1f) else Color.Transparent)
                                            .padding(vertical = 12.dp, horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (cat == "FAVORITES") {
                                            Icon(Icons.Default.Star, null, tint = Color(0xFFFACC15), modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                        } else if (cat == "DOWNLOADED") {
                                            Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF4ADE80), modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                        } else if (cat == "CONTINUE WATCHING") {
                                            Icon(Icons.Default.History, null, tint = Color(0xFFE91E63), modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                        }
                                        Text(
                                            text = cat,
                                            color = if (isSelected) Color.White else Color.Gray,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(count.toString(), color = Color.Gray, fontSize = 11.sp)
                                    }
                                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.05f)))
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    DarkSearchField(seriesSearchQuery, "Search Series") { onSeriesSearchQueryChange(it) }
                                }
                                Box {
                                    Row(
                                        modifier = Modifier
                                            .height(26.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.White.copy(alpha = 0.08f))
                                            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                                            .clickable { showSortMenu = true }
                                            .padding(horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Sort, null, tint = Color.White, modifier = Modifier.size(12.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(sortMode, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    DropdownMenu(
                                        expanded = showSortMenu,
                                        onDismissRequest = { showSortMenu = false },
                                        modifier = Modifier.background(Color(0xFF1E2330))
                                    ) {
                                        listOf("DEFAULT", "A-Z", "Z-A", "RECENT", "RATING").forEach { opt ->
                                            DropdownMenuItem(
                                                text = { Text(opt, color = if (sortMode == opt) Color(0xFFE91E63) else Color.White, fontSize = 11.sp) },
                                                onClick = { onSortModeChange(opt); showSortMenu = false }
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 100.dp),
                                state = gridState,
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 16.dp)
                            ) {
                                items(filteredSeries, key = { it.seriesId }) { series ->
                                    MediaPosterCard(
                                        title = series.name,
                                        posterUrl = series.coverUrl,
                                        rating = series.rating,
                                        isFavorite = favoriteIds.contains(series.seriesId),
                                        isDownloaded = downloadedSeriesNames.contains(series.name),
                                        activeTransfer = null,
                                        fallbackIcon = Icons.Default.VideoLibrary,
                                        onClick = { onSeriesClick(series) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
