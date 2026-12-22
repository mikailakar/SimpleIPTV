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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage

@Composable
fun MoviesScreen(
    playlist: Playlist,
    movies: List<VodItem>,
    isLoading: Boolean,
    errorMessage: String?,
    hideAdultContent: Boolean,
    onTabSelected: (String) -> Unit,
    onBackToPlaylists: () -> Unit,
    onSettingsClick: () -> Unit,
    onExitApp: () -> Unit = {},
    onDownloadsClick: () -> Unit = {},
    onMovieClick: (VodItem) -> Unit,
    onRetry: () -> Unit,
    gridState: LazyGridState = rememberLazyGridState(),
    selectedCategory: String = "ALL",
    onSelectedCategoryChange: (String) -> Unit = {},
    movieSearchQuery: String = "",
    onMovieSearchQueryChange: (String) -> Unit = {},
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

    val offlineMovieKeys = remember(offlineLibrary) {
        offlineLibrary.filter { it.type == "MOVIE" }.associateBy { it.sourceKey }
    }

    var favoriteIds by remember(playlist.id) { mutableStateOf(loadVodFavorites(context, playlist.id)) }
    var continueWatchingIds by remember(playlist.id) { mutableStateOf(loadContinueWatchingMovies(context)) }
    LaunchedEffect(playlist.id) {
        favoriteIds = loadVodFavorites(context, playlist.id)
        continueWatchingIds = loadContinueWatchingMovies(context)
    }
    val continueWatchingSet = remember(continueWatchingIds) { continueWatchingIds.toSet() }
    val safeMovies = remember(movies, hideAdultContent) {
        if (hideAdultContent) movies.filter { !isAdultContent(it.category, it.name) } else movies
    }

    val categories = remember(safeMovies) {
        val base = safeMovies.map { it.category }.distinct()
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

    val filteredMovies = remember(safeMovies, selectedCategory, movieSearchQuery, favoriteIds, offlineMovieKeys, continueWatchingIds, sortMode) {
        val base = when (selectedCategory) {
            "ALL" -> safeMovies
            "FAVORITES" -> safeMovies.filter { favoriteIds.contains(it.streamId) }
            "DOWNLOADED" -> safeMovies.filter { offlineMovieKeys.containsKey(it.streamId) }
            "CONTINUE WATCHING" -> {
                val orderMap = continueWatchingIds.withIndex().associate { (idx, id) -> id to idx }
                safeMovies.filter { continueWatchingSet.contains(it.streamId) }
                    .sortedBy { orderMap[it.streamId] ?: Int.MAX_VALUE }
            }
            else -> safeMovies.filter { it.category == selectedCategory }
        }
        val searched = if (movieSearchQuery.isBlank()) base
        else base.filter { it.name.contains(movieSearchQuery, ignoreCase = true) }

        when (sortMode) {
            "A-Z" -> searched.sortedBy { it.name.lowercase() }
            "Z-A" -> searched.sortedByDescending { it.name.lowercase() }
            "RECENT" -> searched.sortedByDescending { it.addedTimestamp }
            "RATING" -> searched.sortedByDescending { it.rating.toFloatOrNull() ?: 0f }
            else -> searched
        }
    }

    BackHandler(onBack = onBackToPlaylists)

    Box(modifier = Modifier.fillMaxSize().background(rootBgColor)) {
        Column(modifier = Modifier.fillMaxSize().padding(vertical = 4.dp)) {
            PlaylistTopHeader(
                activeTab = "MOVIES",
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
                            Text("Loading movies...", color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
                errorMessage != null && safeMovies.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Movie, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(40.dp))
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
                safeMovies.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Movie, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(44.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                if (playlist.type == "M3U") "No VOD movies detected in this M3U playlist."
                                else "No movies available in this playlist.",
                                color = Color.Gray,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                isLandscape -> {
                    Row(modifier = Modifier.fillMaxSize()) {
                        // Left categories sidebar
                        Column(modifier = Modifier.weight(0.22f).fillMaxHeight()) {
                            Box(modifier = Modifier.padding(horizontal = 8.dp)) {
                                DarkSearchField(categorySearchQuery, "Search Category") { categorySearchQuery = it }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            LazyColumn(modifier = Modifier.fillMaxSize()) {
                                items(filteredCategories) { cat ->
                                    val isSelected = selectedCategory == cat
                                    val count = when (cat) {
                                        "ALL" -> safeMovies.size
                                        "FAVORITES" -> safeMovies.count { favoriteIds.contains(it.streamId) }
                                        "DOWNLOADED" -> safeMovies.count { offlineMovieKeys.containsKey(it.streamId) }
                                        "CONTINUE WATCHING" -> safeMovies.count { continueWatchingSet.contains(it.streamId) }
                                        else -> safeMovies.count { it.category == cat }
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

                        // Right poster grid
                        Column(modifier = Modifier.weight(0.78f).fillMaxHeight().padding(end = 8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    DarkSearchField(movieSearchQuery, "Search Movies") { onMovieSearchQueryChange(it) }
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
                                items(filteredMovies, key = { it.streamId }) { movie ->
                                    MediaPosterCard(
                                        title = movie.name,
                                        posterUrl = movie.posterUrl,
                                        rating = movie.rating,
                                        isFavorite = favoriteIds.contains(movie.streamId),
                                        isDownloaded = offlineMovieKeys.containsKey(movie.streamId),
                                        activeTransfer = activeTransfers[movie.streamId],
                                        fallbackIcon = Icons.Default.Movie,
                                        onClick = { onMovieClick(movie) }
                                    )
                                }
                            }
                        }
                    }
                }
                else -> {
                    // Portrait layout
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
                                        "ALL" -> safeMovies.size
                                        "FAVORITES" -> safeMovies.count { favoriteIds.contains(it.streamId) }
                                        "DOWNLOADED" -> safeMovies.count { offlineMovieKeys.containsKey(it.streamId) }
                                        "CONTINUE WATCHING" -> safeMovies.count { continueWatchingSet.contains(it.streamId) }
                                        else -> safeMovies.count { it.category == cat }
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
                                    DarkSearchField(movieSearchQuery, "Search Movies") { onMovieSearchQueryChange(it) }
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
                                items(filteredMovies, key = { it.streamId }) { movie ->
                                    MediaPosterCard(
                                        title = movie.name,
                                        posterUrl = movie.posterUrl,
                                        rating = movie.rating,
                                        isFavorite = favoriteIds.contains(movie.streamId),
                                        isDownloaded = offlineMovieKeys.containsKey(movie.streamId),
                                        activeTransfer = activeTransfers[movie.streamId],
                                        fallbackIcon = Icons.Default.Movie,
                                        onClick = { onMovieClick(movie) }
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

@Composable
fun MediaPosterCard(
    title: String,
    posterUrl: String?,
    rating: String,
    isFavorite: Boolean,
    isDownloaded: Boolean,
    activeTransfer: ActiveTransfer?,
    fallbackIcon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF151C2C)),
            contentAlignment = Alignment.Center
        ) {
            if (!posterUrl.isNullOrBlank()) {
                SubcomposeAsyncImage(
                    model = posterUrl,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    error = {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(fallbackIcon, null, tint = Color.Gray.copy(alpha = 0.5f), modifier = Modifier.size(32.dp))
                        }
                    }
                )
            } else {
                Icon(fallbackIcon, null, tint = Color.Gray.copy(alpha = 0.5f), modifier = Modifier.size(32.dp))
            }

            if (isFavorite) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .background(Color.Black.copy(alpha = 0.7f), CircleShape)
                        .padding(3.dp)
                ) {
                    Icon(Icons.Default.Star, null, tint = Color(0xFFFACC15), modifier = Modifier.size(11.dp))
                }
            }

            val parsedRating = rating.toFloatOrNull()
            if (parsedRating != null && parsedRating > 0f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .background(Color.Black.copy(alpha = 0.75f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = String.format(java.util.Locale.US, "%.1f", parsedRating),
                        color = Color(0xFFFACC15),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (activeTransfer != null) {
                val pct = if (activeTransfer.totalBytes > 0) {
                    ((activeTransfer.bytesWritten * 100f) / activeTransfer.totalBytes).toInt().coerceIn(0, 100)
                } else -1
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.8f))
                        .padding(vertical = 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (pct >= 0) "Downloading $pct%" else formatFileSize(activeTransfer.bytesWritten),
                        color = Color(0xFF38BDF8),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else if (isDownloaded) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .background(Color.Black.copy(alpha = 0.75f), CircleShape)
                        .padding(2.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF4ADE80), modifier = Modifier.size(14.dp))
                }
            }
        }

        Text(
            text = title,
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 12.sp,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
        )
    }
}
