package com.micka.simpleiptv

import android.content.res.Configuration
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Battery1Bar
import androidx.compose.material.icons.filled.Battery3Bar
import androidx.compose.material.icons.filled.Battery5Bar
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Theaters
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import java.io.File
import java.util.Locale

@Composable
private fun MediaDetailTopBar(
    label: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentTime = rememberUniversalClock()
    val batteryPct = rememberBatteryPercentage()

    val batteryIcon = when {
        batteryPct >= 80 -> Icons.Default.BatteryFull
        batteryPct >= 45 -> Icons.Default.Battery5Bar
        batteryPct >= 20 -> Icons.Default.Battery3Bar
        else -> Icons.Default.Battery1Bar
    }
    val batteryColor = when {
        batteryPct <= 15 -> Color(0xFFEF4444)
        batteryPct <= 30 -> Color(0xFFFACC15)
        else -> Color(0xFF4ADE80)
    }
    val compactStyle = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                style = compactStyle
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = currentTime,
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                style = compactStyle
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    batteryIcon,
                    contentDescription = "Battery",
                    tint = batteryColor,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "$batteryPct%",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    style = compactStyle
                )
            }
        }
    }
}

@Composable
private fun MetadataPill(
    text: String,
    icon: ImageVector? = null,
    iconTint: Color = Color.LightGray,
    textColor: Color = Color.White,
    bgColor: Color = Color.White.copy(alpha = 0.1f)
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(12.dp))
        }
        Text(
            text = text,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

private val castAvatarPalette = listOf(
    Color(0xFF4C1D95),
    Color(0xFF1E3A8A),
    Color(0xFF831843),
    Color(0xFF065F46),
    Color(0xFF7C2D12),
    Color(0xFF334155)
)

private fun actorInitials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2).uppercase(Locale.US)
        else -> "${parts.first().first()}${parts.last().first()}".uppercase(Locale.US)
    }
}

@Composable
private fun ActorAvatar(
    actorName: String,
    photoUrl: String?,
    sizeDp: Int = 52
) {
    val context = LocalContext.current
    val accent = castAvatarPalette[(actorName.hashCode() and Int.MAX_VALUE) % castAvatarPalette.size]
    val imageModel = remember(photoUrl) {
        if (photoUrl.isNullOrBlank()) null
        else ImageRequest.Builder(context)
            .data(photoUrl)
            .setHeader("User-Agent", "SimpleIPTV/1.0 (https://github.com/Micka/SimpleIPTV; android)")
            .crossfade(true)
            .build()
    }
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(accent, Color(0xFF111827))
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (imageModel != null) {
            SubcomposeAsyncImage(
                model = imageModel,
                contentDescription = actorName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = actorInitials(actorName),
                            color = Color.White,
                            fontSize = (sizeDp * 0.28f).sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                error = {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = actorInitials(actorName),
                            color = Color.White,
                            fontSize = (sizeDp * 0.28f).sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            )
        } else {
            Text(
                text = actorInitials(actorName),
                color = Color.White,
                fontSize = (sizeDp * 0.28f).sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun CastSection(
    castCsv: String,
    onActorClick: (String) -> Unit
) {
    val actors = remember(castCsv) {
        castCsv.split(",").map { it.trim() }.filter { it.isNotBlank() && !it.equals("null", ignoreCase = true) }.distinct()
    }
    if (actors.isEmpty()) return

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Cast",
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(end = 4.dp)
        ) {
            items(actors, key = { it }) { actor ->
                var profile by remember(actor) { mutableStateOf<ActorProfileInfo?>(null) }
                LaunchedEffect(actor) {
                    profile = fetchActorProfile(actor)
                }
                Column(
                    modifier = Modifier
                        .width(70.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onActorClick(actor) }
                        .padding(vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ActorAvatar(actorName = actor, photoUrl = profile?.photoUrl, sizeDp = 52)
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = actor,
                        color = Color.LightGray,
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoDetailRow(
    icon: ImageVector,
    label: String,
    value: String,
    iconTint: Color = Color(0xFFE91E63)
) {
    if (value.isBlank()) return
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = iconTint,
            modifier = Modifier
                .padding(top = 1.dp)
                .size(16.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                color = Color.Gray,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = value,
                color = Color.LightGray,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
    }
}

private fun formatRatingLabel(raw: String): String {
    val parsed = raw.toFloatOrNull() ?: return ""
    if (parsed <= 0f) return ""
    return String.format(Locale.US, "%.1f", parsed)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MovieDetailScreen(
    playlist: Playlist,
    movie: VodItem,
    onBack: () -> Unit,
    onPlayMovie: (VodPlaybackRequest) -> Unit,
    onActorClick: (String) -> Unit
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val bgColorSetting = getSetting(context, "BG_COLOR", "DARK")
    val rootBgColor = if (bgColorSetting == "BLACK") Color.Black else Color(0xFF070B14)

    val activeTransfers by MediaTransferManager.activeTransfers.collectAsState()
    val offlineLibrary by MediaTransferManager.offlineLibrary.collectAsState()
    val offlineItem = remember(offlineLibrary, movie.streamId) {
        offlineLibrary.firstOrNull { it.type == "MOVIE" && it.sourceKey == movie.streamId }
    }
    val activeTransfer = activeTransfers[movie.streamId]

    var isFavorite by remember(playlist.id, movie.streamId) {
        mutableStateOf(loadVodFavorites(context, playlist.id).contains(movie.streamId))
    }

    var vodInfo by remember(movie.streamId) { mutableStateOf<VodInfo?>(null) }
    var isLoading by remember(movie.streamId) { mutableStateOf(true) }

    LaunchedEffect(movie.streamId) {
        isLoading = true
        val fetched = fetchVodInfo(playlist, movie.streamId)
        vodInfo = fetched
        if (fetched != null && fetched.cast.isNotBlank()) {
            recordVodCast(context, movie.streamId, fetched.cast)
        }
        isLoading = false
    }

    val savedPos = remember(movie.streamId) { getVodPosition(context, "movie_${movie.streamId}") }
    val savedDur = remember(movie.streamId) { getVodDuration(context, "movie_${movie.streamId}") }

    val resolvedPoster = vodInfo?.posterUrl ?: movie.posterUrl
    val resolvedBackdrop = vodInfo?.backdropUrl ?: resolvedPoster
    val resolvedExt = vodInfo?.containerExtension ?: movie.containerExtension.ifBlank { "mp4" }
    val rawRating = vodInfo?.rating?.takeIf { it.isNotBlank() && it != "0" } ?: movie.rating
    val ratingLabel = formatRatingLabel(rawRating)
    val releaseYear = extractReleaseYear(vodInfo?.releaseDate.orEmpty())
    val prettyDuration = formatPrettyDuration(vodInfo?.duration.orEmpty(), vodInfo?.durationSecs ?: 0L)
    val trailerUrl = buildYoutubeTrailerUrl(vodInfo?.youtubeTrailer.orEmpty())

    fun toggleFavorite() {
        val current = loadVodFavorites(context, playlist.id)
        val updated = if (current.contains(movie.streamId)) {
            current - movie.streamId
        } else {
            current + movie.streamId
        }
        saveVodFavorites(context, playlist.id, updated)
        isFavorite = updated.contains(movie.streamId)
    }

    fun playMovie() {
        val fileExists = offlineItem != null && File(offlineItem.filePath).exists()
        val playUri = if (fileExists) {
            Uri.fromFile(File(offlineItem!!.filePath)).toString()
        } else if (playlist.type == "XTREAM" && !movie.streamId.startsWith("m3u_")) {
            val baseUrl = cleanBaseUrl(playlist.url)
            "$baseUrl/movie/${playlist.username}/${playlist.password}/${movie.streamId}.$resolvedExt"
        } else {
            movie.streamUrl
        }
        onPlayMovie(
            VodPlaybackRequest(
                title = movie.name,
                subtitle = movie.category,
                uri = playUri,
                mediaKey = "movie_${movie.streamId}",
                posterUrl = resolvedPoster,
                returnScreen = "MOVIE_DETAIL"
            )
        )
    }

    fun startDownload() {
        val baseUrl = cleanBaseUrl(playlist.url)
        val downloadUrl = if (playlist.type == "XTREAM" && !movie.streamId.startsWith("m3u_")) {
            "$baseUrl/movie/${playlist.username}/${playlist.password}/${movie.streamId}.$resolvedExt"
        } else {
            movie.streamUrl
        }
        MediaTransferManager.startDownload(
            context = context,
            playlistId = playlist.id,
            type = "MOVIE",
            sourceKey = movie.streamId,
            title = movie.name,
            subtitle = movie.category,
            streamUrl = downloadUrl,
            extension = resolvedExt,
            posterUrl = resolvedPoster
        )
    }

    BackHandler(onBack = onBack)

    Box(modifier = Modifier.fillMaxSize().background(rootBgColor)) {
        // Subtle backdrop image behind top section
        if (!resolvedBackdrop.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isLandscape) 260.dp else 300.dp)
            ) {
                SubcomposeAsyncImage(
                    model = resolvedBackdrop,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    alpha = 0.38f
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    rootBgColor.copy(alpha = 0.5f),
                                    rootBgColor.copy(alpha = 0.72f),
                                    rootBgColor
                                )
                            )
                        )
                )
            }
        }

        Column(modifier = Modifier.fillMaxSize()) {
            MediaDetailTopBar(
                label = "Movie",
                onBack = onBack,
                modifier = Modifier.padding(top = 4.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = if (isLandscape) 20.dp else 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero: Poster + Core Metadata
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .width(if (isLandscape) 124.dp else 112.dp)
                            .aspectRatio(2f / 3f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF151C2C))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!resolvedPoster.isNullOrBlank()) {
                            SubcomposeAsyncImage(
                                model = resolvedPoster,
                                contentDescription = movie.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                                error = {
                                    Icon(Icons.Default.Movie, null, tint = Color.Gray, modifier = Modifier.size(34.dp))
                                }
                            )
                        } else {
                            Icon(Icons.Default.Movie, null, tint = Color.Gray, modifier = Modifier.size(34.dp))
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text(
                            text = movie.name,
                            color = Color.White,
                            fontSize = if (isLandscape) 20.sp else 18.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = if (isLandscape) 24.sp else 22.sp
                        )

                        // Category badge
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(Color(0xFFE91E63).copy(alpha = 0.18f))
                                .border(1.dp, Color(0xFFE91E63).copy(alpha = 0.4f), RoundedCornerShape(5.dp))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = movie.category,
                                color = Color(0xFFFF7AA2),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Metadata pills (Year, Duration, Rating)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (releaseYear.isNotBlank()) {
                                MetadataPill(text = releaseYear)
                            }
                            if (prettyDuration.isNotBlank()) {
                                MetadataPill(
                                    text = prettyDuration,
                                    icon = Icons.Default.Schedule,
                                    iconTint = Color(0xFF93C5FD)
                                )
                            }
                            if (ratingLabel.isNotBlank()) {
                                MetadataPill(
                                    text = ratingLabel,
                                    icon = Icons.Default.Star,
                                    iconTint = Color(0xFFFACC15),
                                    textColor = Color(0xFFFACC15),
                                    bgColor = Color(0xFFFACC15).copy(alpha = 0.14f)
                                )
                            }
                            if (offlineItem != null) {
                                MetadataPill(
                                    text = "Offline • ${formatFileSize(offlineItem.sizeBytes)}",
                                    icon = Icons.Default.CheckCircle,
                                    iconTint = Color(0xFF4ADE80),
                                    textColor = Color(0xFF4ADE80),
                                    bgColor = Color(0xFF166534).copy(alpha = 0.3f)
                                )
                            }
                        }

                        if (!vodInfo?.releaseDate.isNullOrBlank() && vodInfo!!.releaseDate.trim() != releaseYear) {
                            Text(
                                text = "Released: ${vodInfo!!.releaseDate.trim()}",
                                color = Color.Gray,
                                fontSize = 10.sp
                            )
                        }

                        if (isLoading) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = Color(0xFFE91E63),
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text("Loading movie details...", color = Color.Gray, fontSize = 11.sp)
                            }
                        }
                    }
                }

                // Watch progress indicator if partially watched
                if (savedPos > 0L && savedDur > 0L) {
                    val progress = (savedPos.toFloat() / savedDur.toFloat()).coerceIn(0f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Watch Progress",
                                color = Color.Gray,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "(${formatDuration(savedPos / 1000)} / ${formatDuration(savedDur / 1000)})",
                                color = Color.LightGray,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)),
                            color = Color(0xFFE91E63),
                            trackColor = Color.White.copy(alpha = 0.12f)
                        )
                    }
                }

                // Actions row (mobile-friendly touch targets)
                val primaryText = when {
                    offlineItem != null -> "Play Offline"
                    savedPos > 5_000L -> "Resume (${formatDuration(savedPos / 1000)})"
                    else -> "Watch Now"
                }
                val primaryBg = if (offlineItem != null) Color(0xFF16A34A) else Color(0xFFE91E63)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = ::playMovie,
                            modifier = Modifier.weight(1f).height(42.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = primaryBg),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = primaryText,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (trailerUrl != null) {
                            OutlinedButton(
                                onClick = { runCatching { uriHandler.openUri(trailerUrl) } },
                                modifier = Modifier.height(42.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color.White.copy(alpha = 0.06f),
                                    contentColor = Color.White
                                ),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                                contentPadding = PaddingValues(horizontal = 12.dp)
                            ) {
                                Icon(Icons.Default.SmartDisplay, null, tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Trailer", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Download / Queued / Pause-Resume / Cancel / Delete
                        when {
                            activeTransfer != null && activeTransfer.isQueued -> {
                                Button(
                                    onClick = { MediaTransferManager.cancelTransfer(movie.streamId) },
                                    modifier = Modifier.weight(1f).height(42.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155)),
                                    contentPadding = PaddingValues(horizontal = 10.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Cancel", tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Cancel (Queued)", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                }
                            }
                            activeTransfer != null -> {
                                Button(
                                    onClick = {
                                        if (activeTransfer.isPaused) {
                                            MediaTransferManager.resumeDownload(context, movie.streamId)
                                        } else {
                                            MediaTransferManager.pauseDownload(movie.streamId)
                                        }
                                    },
                                    modifier = Modifier.weight(1f).height(42.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (activeTransfer.isPaused) Color(0xFF16A34A) else Color(0xFFB45309)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                ) {
                                    Icon(
                                        if (activeTransfer.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (activeTransfer.isPaused) "Resume" else "Pause",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                                Button(
                                    onClick = { MediaTransferManager.cancelTransfer(movie.streamId) },
                                    modifier = Modifier.height(42.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155)),
                                    contentPadding = PaddingValues(horizontal = 10.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Cancel", tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Cancel", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            offlineItem != null -> {
                                Button(
                                    onClick = { MediaTransferManager.deleteOfflineItem(context, offlineItem.id) },
                                    modifier = Modifier.weight(1f).height(42.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7F1D1D))
                                ) {
                                    Icon(Icons.Default.Delete, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "Delete (${formatFileSize(offlineItem.sizeBytes)})",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }
                            else -> {
                                Button(
                                    onClick = ::startDownload,
                                    modifier = Modifier.weight(1f).height(42.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E3A8A))
                                ) {
                                    Icon(Icons.Default.Download, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "Download",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        // Favorite toggle
                        OutlinedButton(
                            onClick = ::toggleFavorite,
                            modifier = Modifier.weight(1f).height(42.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isFavorite) Color(0xFFFACC15).copy(alpha = 0.14f) else Color.White.copy(alpha = 0.06f),
                                contentColor = if (isFavorite) Color(0xFFFACC15) else Color.White
                            ),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isFavorite) Color(0xFFFACC15).copy(alpha = 0.5f) else Color.White.copy(alpha = 0.18f)
                            )
                        ) {
                            Icon(
                                if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = "Favorite",
                                tint = if (isFavorite) Color(0xFFFACC15) else Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isFavorite) "Favorited" else "Favorite",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }

                    // Active download progress bar
                    if (activeTransfer != null) {
                        if (activeTransfer.isQueued) {
                            Text("Queued — waiting for current download to finish", color = Color(0xFF94A3B8), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        } else {
                            val barColor = if (activeTransfer.isPaused) Color(0xFFFACC15) else Color(0xFF38BDF8)
                            val prefix = if (activeTransfer.isPaused) "Paused" else "Downloading"
                            val progress = if (activeTransfer.totalBytes > 0) {
                                (activeTransfer.bytesWritten.toFloat() / activeTransfer.totalBytes.toFloat()).coerceIn(0f, 1f)
                            } else null
                            val label = if (progress != null) {
                                "$prefix • ${(progress * 100).toInt()}% (${formatFileSize(activeTransfer.bytesWritten)} / ${formatFileSize(activeTransfer.totalBytes)})"
                            } else {
                                "$prefix... ${formatFileSize(activeTransfer.bytesWritten)}"
                            }
                            Text(label, color = barColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            if (progress != null) {
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                                    color = barColor,
                                    trackColor = Color.White.copy(alpha = 0.1f)
                                )
                            } else if (!activeTransfer.isPaused) {
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                                    color = barColor,
                                    trackColor = Color.White.copy(alpha = 0.1f)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(Color.White.copy(alpha = 0.1f))
                                )
                            }
                        }
                    }
                }

                // Plot / Overview
                if (!vodInfo?.plot.isNullOrBlank()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Overview",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = vodInfo!!.plot,
                            color = Color.LightGray,
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp
                        )
                    }
                }

                // Genre & Director
                val genre = vodInfo?.genre.orEmpty()
                val director = vodInfo?.director.orEmpty()
                if (genre.isNotBlank() || director.isNotBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.04f))
                            .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(10.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (genre.isNotBlank()) {
                            InfoDetailRow(
                                icon = Icons.Default.Theaters,
                                label = "Genre",
                                value = genre
                            )
                        }
                        if (director.isNotBlank()) {
                            InfoDetailRow(
                                icon = Icons.Default.Person,
                                label = "Director",
                                value = director,
                                iconTint = Color(0xFF93C5FD)
                            )
                        }
                    }
                }

                // Cast horizontal avatars
                CastSection(castCsv = vodInfo?.cast.orEmpty(), onActorClick = onActorClick)

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeriesDetailScreen(
    playlist: Playlist,
    series: SeriesItem,
    onBack: () -> Unit,
    onPlayEpisode: (VodPlaybackRequest) -> Unit,
    onActorClick: (String) -> Unit
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val bgColorSetting = getSetting(context, "BG_COLOR", "DARK")
    val rootBgColor = if (bgColorSetting == "BLACK") Color.Black else Color(0xFF070B14)

    val activeTransfers by MediaTransferManager.activeTransfers.collectAsState()
    val offlineLibrary by MediaTransferManager.offlineLibrary.collectAsState()
    val offlineEpisodesByKey = remember(offlineLibrary) {
        offlineLibrary.filter { it.type == "EPISODE" }.associateBy { it.sourceKey }
    }

    var isFavorite by remember(playlist.id, series.seriesId) {
        mutableStateOf(loadSeriesFavorites(context, playlist.id).contains(series.seriesId))
    }

    var seriesInfo by remember(series.seriesId) { mutableStateOf<SeriesInfo?>(null) }
    var isLoading by remember(series.seriesId) { mutableStateOf(true) }
    var selectedSeason by remember(series.seriesId) {
        mutableIntStateOf(getSeriesLastSeason(context, series.seriesId) ?: 1)
    }

    LaunchedEffect(series.seriesId) {
        isLoading = true
        val fetched = fetchSeriesInfo(playlist, series)
        seriesInfo = fetched
        if (fetched != null && fetched.seasons.isNotEmpty()) {
            val allEps = fetched.seasons.entries.sortedBy { it.key }.flatMap { it.value }
            val mostRecentEp = allEps
                .filter { getVodLastWatchedAt(context, "ep_${it.id}") > 0L || getVodPosition(context, "ep_${it.id}") > 5_000L }
                .maxByOrNull { getVodLastWatchedAt(context, "ep_${it.id}") }
            val savedSeason = getSeriesLastSeason(context, series.seriesId)
            val resolvedSeason = when {
                mostRecentEp != null && fetched.seasons.containsKey(mostRecentEp.seasonNum) -> mostRecentEp.seasonNum
                savedSeason != null && fetched.seasons.containsKey(savedSeason) -> savedSeason
                else -> fetched.seasons.keys.minOrNull() ?: 1
            }
            selectedSeason = resolvedSeason
        }
        isLoading = false
    }

    val seasonNumbers = remember(seriesInfo) { seriesInfo?.seasons?.keys?.sorted() ?: emptyList() }
    val episodes = remember(seriesInfo, selectedSeason) { seriesInfo?.seasons?.get(selectedSeason) ?: emptyList() }

    val resolvedCover = seriesInfo?.coverUrl ?: series.coverUrl
    val resolvedBackdrop = seriesInfo?.backdropUrl ?: resolvedCover
    val rawRating = seriesInfo?.rating?.takeIf { it.isNotBlank() && it != "0" } ?: series.rating
    val ratingLabel = formatRatingLabel(rawRating)
    val releaseDate = seriesInfo?.releaseDate?.takeIf { it.isNotBlank() } ?: series.releaseDate
    val releaseYear = extractReleaseYear(releaseDate)
    val plot = seriesInfo?.plot?.takeIf { it.isNotBlank() } ?: series.plot
    val genre = seriesInfo?.genre?.takeIf { it.isNotBlank() } ?: series.genre
    val director = seriesInfo?.director?.takeIf { it.isNotBlank() } ?: series.director
    val cast = seriesInfo?.cast?.takeIf { it.isNotBlank() } ?: series.cast
    val trailerUrl = buildYoutubeTrailerUrl(
        seriesInfo?.youtubeTrailer?.takeIf { it.isNotBlank() } ?: series.youtubeTrailer.orEmpty()
    )

    fun episodeTag(ep: EpisodeItem): String =
        String.format(Locale.US, "S%02dE%02d", ep.seasonNum, ep.episodeNum)

    fun toggleFavorite() {
        val current = loadSeriesFavorites(context, playlist.id)
        val updated = if (current.contains(series.seriesId)) {
            current - series.seriesId
        } else {
            current + series.seriesId
        }
        saveSeriesFavorites(context, playlist.id, updated)
        isFavorite = updated.contains(series.seriesId)
    }

    fun playEpisodeFromList(epList: List<EpisodeItem>, startIndex: Int) {
        if (epList.isEmpty() || startIndex !in epList.indices) return
        saveSeriesLastSeason(context, series.seriesId, epList[startIndex].seasonNum)
        markContinueWatchingSeries(context, series.seriesId)
        val queue = epList.map { epItem ->
            val off = offlineEpisodesByKey[epItem.id]
            val useFile = off != null && File(off.filePath).exists()
            VodPlaybackRequest(
                title = "${episodeTag(epItem)} - ${epItem.title}",
                subtitle = series.name,
                uri = if (useFile) Uri.fromFile(File(off!!.filePath)).toString() else epItem.streamUrl,
                mediaKey = "ep_${epItem.id}",
                posterUrl = epItem.posterUrl ?: resolvedCover,
                returnScreen = "SERIES_DETAIL",
                seriesId = series.seriesId
            )
        }
        onPlayEpisode(
            queue[startIndex].copy(
                queue = queue,
                currentIndex = startIndex,
                returnScreen = "SERIES_DETAIL"
            )
        )
    }

    // Find resume candidate across all seasons by most recently watched timestamp
    val allEpisodes = remember(seriesInfo) {
        seriesInfo?.seasons?.entries?.sortedBy { it.key }?.flatMap { it.value } ?: emptyList()
    }
    val resumeCandidate = remember(allEpisodes, episodes) {
        val mostRecent = allEpisodes
            .filter { getVodLastWatchedAt(context, "ep_${it.id}") > 0L || getVodPosition(context, "ep_${it.id}") > 5_000L }
            .maxByOrNull { getVodLastWatchedAt(context, "ep_${it.id}") }
        mostRecent ?: episodes.firstOrNull() ?: allEpisodes.firstOrNull()
    }

    BackHandler(onBack = onBack)

    Box(modifier = Modifier.fillMaxSize().background(rootBgColor)) {
        // Subtle backdrop image behind top section
        if (!resolvedBackdrop.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isLandscape) 260.dp else 300.dp)
            ) {
                SubcomposeAsyncImage(
                    model = resolvedBackdrop,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    alpha = 0.36f
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    rootBgColor.copy(alpha = 0.5f),
                                    rootBgColor.copy(alpha = 0.72f),
                                    rootBgColor
                                )
                            )
                        )
                )
            }
        }

        Column(modifier = Modifier.fillMaxSize()) {
            MediaDetailTopBar(
                label = "Series",
                onBack = onBack,
                modifier = Modifier.padding(top = 4.dp)
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = if (isLandscape) 20.dp else 14.dp,
                    end = if (isLandscape) 20.dp else 14.dp,
                    top = 10.dp,
                    bottom = 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Hero header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .width(if (isLandscape) 124.dp else 112.dp)
                                .aspectRatio(2f / 3f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF151C2C))
                                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!resolvedCover.isNullOrBlank()) {
                                SubcomposeAsyncImage(
                                    model = resolvedCover,
                                    contentDescription = series.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                    error = {
                                        Icon(Icons.Default.VideoLibrary, null, tint = Color.Gray, modifier = Modifier.size(34.dp))
                                    }
                                )
                            } else {
                                Icon(Icons.Default.VideoLibrary, null, tint = Color.Gray, modifier = Modifier.size(34.dp))
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Text(
                                text = series.name,
                                color = Color.White,
                                fontSize = if (isLandscape) 20.sp else 18.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = if (isLandscape) 24.sp else 22.sp
                            )

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Color(0xFFE91E63).copy(alpha = 0.18f))
                                    .border(1.dp, Color(0xFFE91E63).copy(alpha = 0.4f), RoundedCornerShape(5.dp))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = series.category,
                                    color = Color(0xFFFF7AA2),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (releaseYear.isNotBlank()) {
                                    MetadataPill(text = releaseYear)
                                }
                                if (seasonNumbers.isNotEmpty()) {
                                    val countText = if (seasonNumbers.size == 1) "1 Season" else "${seasonNumbers.size} Seasons"
                                    MetadataPill(text = countText)
                                }
                                if (ratingLabel.isNotBlank()) {
                                    MetadataPill(
                                        text = ratingLabel,
                                        icon = Icons.Default.Star,
                                        iconTint = Color(0xFFFACC15),
                                        textColor = Color(0xFFFACC15),
                                        bgColor = Color(0xFFFACC15).copy(alpha = 0.14f)
                                    )
                                }
                            }

                            if (releaseDate.isNotBlank() && releaseDate.trim() != releaseYear) {
                                Text(
                                    text = "Released: ${releaseDate.trim()}",
                                    color = Color.Gray,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }

                // Action buttons row
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val primaryLabel = if (resumeCandidate != null && getVodPosition(context, "ep_${resumeCandidate.id}") > 5_000L) {
                            "Resume ${episodeTag(resumeCandidate)}"
                        } else {
                            "Watch Now"
                        }
                        Button(
                            onClick = {
                                val target = resumeCandidate ?: return@Button
                                val seasonList = seriesInfo?.seasons?.get(target.seasonNum) ?: listOf(target)
                                val idx = seasonList.indexOfFirst { it.id == target.id }.coerceAtLeast(0)
                                playEpisodeFromList(seasonList, idx)
                            },
                            enabled = resumeCandidate != null,
                            modifier = Modifier.weight(1f).height(42.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFE91E63),
                                disabledContainerColor = Color(0xFFE91E63).copy(alpha = 0.35f)
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = primaryLabel,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (trailerUrl != null) {
                            OutlinedButton(
                                onClick = { runCatching { uriHandler.openUri(trailerUrl) } },
                                modifier = Modifier.height(42.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color.White.copy(alpha = 0.06f),
                                    contentColor = Color.White
                                ),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                                contentPadding = PaddingValues(horizontal = 11.dp)
                            ) {
                                Icon(Icons.Default.SmartDisplay, null, tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Trailer", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        OutlinedButton(
                            onClick = ::toggleFavorite,
                            modifier = Modifier.height(42.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isFavorite) Color(0xFFFACC15).copy(alpha = 0.14f) else Color.White.copy(alpha = 0.06f),
                                contentColor = if (isFavorite) Color(0xFFFACC15) else Color.White
                            ),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isFavorite) Color(0xFFFACC15).copy(alpha = 0.5f) else Color.White.copy(alpha = 0.18f)
                            ),
                            contentPadding = PaddingValues(horizontal = 11.dp)
                        ) {
                            Icon(
                                if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = "Favorite",
                                tint = if (isFavorite) Color(0xFFFACC15) else Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                            if (isLandscape) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isFavorite) "Favorited" else "Favorite",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // Plot / Overview
                if (plot.isNotBlank()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Overview",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = plot,
                                color = Color.LightGray,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }

                // Genre & Director
                if (genre.isNotBlank() || director.isNotBlank()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.04f))
                                .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(10.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (genre.isNotBlank()) {
                                InfoDetailRow(
                                    icon = Icons.Default.Theaters,
                                    label = "Genre",
                                    value = genre
                                )
                            }
                            if (director.isNotBlank()) {
                                InfoDetailRow(
                                    icon = Icons.Default.Person,
                                    label = "Director",
                                    value = director,
                                    iconTint = Color(0xFF93C5FD)
                                )
                            }
                        }
                    }
                }

                // Cast horizontal row
                if (cast.isNotBlank()) {
                    item {
                        CastSection(castCsv = cast, onActorClick = onActorClick)
                    }
                }

                // Seasons & Episodes Header
                if (isLoading) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = Color(0xFFE91E63))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Loading seasons & episodes...", color = Color.Gray, fontSize = 12.sp)
                            }
                        }
                    }
                } else if (seasonNumbers.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No episodes available for this series.", color = Color.Gray, fontSize = 12.sp)
                        }
                    }
                } else {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LazyRow(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(seasonNumbers, key = { it }) { seasonNum ->
                                    val isSelected = seasonNum == selectedSeason
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (isSelected) Color(0xFFE91E63) else Color.White.copy(alpha = 0.08f))
                                            .clickable {
                                                selectedSeason = seasonNum
                                                saveSeriesLastSeason(context, series.seriesId, seasonNum)
                                            }
                                            .padding(horizontal = 13.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = "Season $seasonNum",
                                            color = if (isSelected) Color.White else Color.LightGray,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            val activeSeasonKeys = episodes.map { it.id }.filter { activeTransfers.containsKey(it) }
                            val isSeasonDownloading = activeSeasonKeys.isNotEmpty()
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSeasonDownloading) Color(0xFFB91C1C) else Color(0xFF1E3A8A))
                                    .clickable {
                                        if (isSeasonDownloading) {
                                            MediaTransferManager.cancelTransfers(activeSeasonKeys)
                                        } else {
                                            val requests = episodes
                                                .sortedBy { it.episodeNum }
                                                .filter { !offlineEpisodesByKey.containsKey(it.id) && !activeTransfers.containsKey(it.id) }
                                                .map { ep ->
                                                    MediaTransferManager.DownloadRequest(
                                                        playlistId = playlist.id,
                                                        type = "EPISODE",
                                                        sourceKey = ep.id,
                                                        title = "${episodeTag(ep)} - ${ep.title}",
                                                        subtitle = "${series.name} • Season ${ep.seasonNum}",
                                                        streamUrl = ep.streamUrl,
                                                        extension = ep.containerExtension,
                                                        posterUrl = ep.posterUrl ?: resolvedCover
                                                    )
                                                }
                                            if (requests.isNotEmpty()) {
                                                MediaTransferManager.enqueueDownloads(context, requests)
                                            }
                                        }
                                    }
                                    .padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    if (isSeasonDownloading) Icons.Default.Close else Icons.Default.Download,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isSeasonDownloading) "Cancel Download" else "Download Season",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Episodes list
                    items(episodes, key = { it.id }) { ep ->
                        val offItem = offlineEpisodesByKey[ep.id]
                        val transfer = activeTransfers[ep.id]
                        val epPos = getVodPosition(context, "ep_${ep.id}")
                        val epDur = getVodDuration(context, "ep_${ep.id}")
                            .takeIf { it > 0L }
                            ?: parseDurationToMs(ep.duration, ep.durationSecs)
                        val epProgress = if (epPos > 0L && epDur > 0L) {
                            (epPos.toFloat() / epDur.toFloat()).coerceIn(0f, 1f)
                        } else 0f
                        val epPrettyDur = formatPrettyDuration(ep.duration, ep.durationSecs)

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.05f))
                                .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(10.dp))
                                .clickable {
                                    val idx = episodes.indexOfFirst { it.id == ep.id }.coerceAtLeast(0)
                                    playEpisodeFromList(episodes, idx)
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(76.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // 100%-height 16:9 thumbnail flush to card top/bottom/left
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .aspectRatio(16f / 9f)
                                        .background(Color(0xFF151C2C)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!ep.posterUrl.isNullOrBlank()) {
                                        SubcomposeAsyncImage(
                                            model = ep.posterUrl,
                                            contentDescription = ep.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                            error = {
                                                Icon(Icons.Default.PlayArrow, null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(22.dp))
                                            }
                                        )
                                    } else {
                                        Icon(Icons.Default.PlayArrow, null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(22.dp))
                                    }

                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(4.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color.Black.copy(alpha = 0.78f))
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = episodeTag(ep),
                                            color = Color(0xFFFF7AA2),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                // Episode info
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
                                ) {
                                    Text(
                                        text = ep.title,
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        lineHeight = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val hasMetaOrPlot = epPrettyDur.isNotBlank() || offItem != null || ep.plot.isNotBlank()
                                    if (hasMetaOrPlot) {
                                        val metaAndPlot = buildAnnotatedString {
                                            var hasPrefix = false
                                            if (epPrettyDur.isNotBlank()) {
                                                withStyle(
                                                    SpanStyle(
                                                        color = Color(0xFF93C5FD),
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                ) {
                                                    append(epPrettyDur)
                                                }
                                                hasPrefix = true
                                            }
                                            if (offItem != null) {
                                                if (hasPrefix) {
                                                    withStyle(SpanStyle(color = Color.Gray, fontSize = 9.5.sp)) {
                                                        append(" • ")
                                                    }
                                                }
                                                withStyle(
                                                    SpanStyle(
                                                        color = Color(0xFF4ADE80),
                                                        fontSize = 9.5.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                ) {
                                                    append("Offline • ${formatFileSize(offItem.sizeBytes)}")
                                                }
                                                hasPrefix = true
                                            }
                                            if (ep.plot.isNotBlank()) {
                                                if (hasPrefix) {
                                                    withStyle(SpanStyle(color = Color.Gray, fontSize = 9.5.sp)) {
                                                        append(" • ")
                                                    }
                                                }
                                                withStyle(SpanStyle(color = Color.Gray, fontSize = 9.5.sp)) {
                                                    append(ep.plot)
                                                }
                                            }
                                        }
                                        Text(
                                            text = metaAndPlot,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            lineHeight = 13.sp
                                        )
                                    }
                                }

                                // Right column: centered download / queue / pause-resume / cancel / offline controls
                                Column(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .padding(end = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    when {
                                        transfer != null && transfer.isQueued -> {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(26.dp)
                                                        .clip(CircleShape)
                                                        .background(Color.White.copy(alpha = 0.10f))
                                                        .clickable { MediaTransferManager.cancelTransfer(ep.id) },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Default.Close, contentDescription = "Cancel", tint = Color(0xFFEF4444), modifier = Modifier.size(14.dp))
                                                }
                                                Text(
                                                    text = "Queued",
                                                    color = Color(0xFF94A3B8),
                                                    fontSize = 8.5.sp,
                                                    lineHeight = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        transfer != null -> {
                                            val sizeText = if (transfer.totalBytes > 0) {
                                                "${formatFileSize(transfer.bytesWritten)} / ${formatFileSize(transfer.totalBytes)}"
                                            } else {
                                                formatFileSize(transfer.bytesWritten)
                                            }
                                            val dlText = if (transfer.isPaused) "Paused • $sizeText" else sizeText
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(26.dp)
                                                            .clip(CircleShape)
                                                            .background(Color.White.copy(alpha = 0.10f))
                                                            .clickable {
                                                                if (transfer.isPaused) MediaTransferManager.resumeDownload(context, ep.id)
                                                                else MediaTransferManager.pauseDownload(ep.id)
                                                            },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            if (transfer.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                                            contentDescription = if (transfer.isPaused) "Resume" else "Pause",
                                                            tint = if (transfer.isPaused) Color(0xFF4ADE80) else Color(0xFFFACC15),
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .size(26.dp)
                                                            .clip(CircleShape)
                                                            .background(Color.White.copy(alpha = 0.10f))
                                                            .clickable { MediaTransferManager.cancelTransfer(ep.id) },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(Icons.Default.Close, contentDescription = "Cancel", tint = Color(0xFFEF4444), modifier = Modifier.size(14.dp))
                                                    }
                                                }
                                                Text(
                                                    text = dlText,
                                                    color = if (transfer.isPaused) Color(0xFFFACC15) else Color(0xFF38BDF8),
                                                    fontSize = 8.5.sp,
                                                    lineHeight = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        offItem != null -> {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.CheckCircle, contentDescription = "Offline", tint = Color(0xFF4ADE80), modifier = Modifier.size(16.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .size(26.dp)
                                                        .clickable { MediaTransferManager.deleteOfflineItem(context, offItem.id) },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                        else -> {
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clickable {
                                                        MediaTransferManager.startDownload(
                                                            context = context,
                                                            playlistId = playlist.id,
                                                            type = "EPISODE",
                                                            sourceKey = ep.id,
                                                            title = "${episodeTag(ep)} - ${ep.title}",
                                                            subtitle = "${series.name} • Season ${ep.seasonNum}",
                                                            streamUrl = ep.streamUrl,
                                                            extension = ep.containerExtension,
                                                            posterUrl = ep.posterUrl ?: resolvedCover
                                                        )
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Default.Download, contentDescription = "Download", tint = Color(0xFF93C5FD), modifier = Modifier.size(19.dp))
                                            }
                                        }
                                    }
                                }
                            }

                            // Floating bottom bar: always keep pink watch progress
                            if (epProgress > 0f) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .fillMaxWidth(epProgress)
                                        .height(2.5.dp)
                                        .background(Color(0xFFE91E63))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActorDetailScreen(
    actorName: String,
    playlist: Playlist,
    movies: List<VodItem>,
    seriesList: List<SeriesItem>,
    isSeriesLoading: Boolean,
    sourceMovie: VodItem? = null,
    sourceSeries: SeriesItem? = null,
    onBack: () -> Unit,
    onMovieClick: (VodItem) -> Unit,
    onSeriesClick: (SeriesItem) -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val bgColorSetting = getSetting(context, "BG_COLOR", "DARK")
    val rootBgColor = if (bgColorSetting == "BLACK") Color.Black else Color(0xFF070B14)

    val offlineLibrary by MediaTransferManager.offlineLibrary.collectAsState()
    val offlineMovieKeys = remember(offlineLibrary) {
        offlineLibrary.filter { it.type == "MOVIE" }.map { it.sourceKey }.toSet()
    }
    val downloadedSeriesNames = remember(offlineLibrary) {
        offlineLibrary.filter { it.type == "EPISODE" }.map { it.subtitle.substringBefore(" • ") }.toSet()
    }
    val favMovies = remember(playlist.id) { loadVodFavorites(context, playlist.id).toSet() }
    val favSeries = remember(playlist.id) { loadSeriesFavorites(context, playlist.id).toSet() }

    var profile by remember(actorName) { mutableStateOf<ActorProfileInfo?>(null) }
    var isLoadingProfile by remember(actorName) { mutableStateOf(true) }

    LaunchedEffect(actorName) {
        isLoadingProfile = true
        profile = fetchActorProfile(actorName)
        isLoadingProfile = false
    }

    val castCache = remember(playlist.id, sourceMovie?.streamId) { loadVodCastCache(context) }

    val actorMovies = remember(actorName, movies, castCache, sourceMovie) {
        val list = movies.filter { movie ->
            val cachedCast = castCache[movie.streamId].orEmpty()
            cachedCast.contains(actorName, ignoreCase = true)
        }.toMutableList()
        if (sourceMovie != null && list.none { it.streamId == sourceMovie.streamId }) {
            list.add(0, sourceMovie)
        }
        list
    }

    val actorSeries = remember(actorName, seriesList, sourceSeries) {
        val list = seriesList.filter { s ->
            s.cast.contains(actorName, ignoreCase = true)
        }.toMutableList()
        if (sourceSeries != null && list.none { it.seriesId == sourceSeries.seriesId }) {
            list.add(0, sourceSeries)
        }
        list
    }

    BackHandler(onBack = onBack)

    Box(modifier = Modifier.fillMaxSize().background(rootBgColor)) {
        Column(modifier = Modifier.fillMaxSize()) {
            MediaDetailTopBar(
                label = "Cast",
                onBack = onBack,
                modifier = Modifier.padding(top = 4.dp)
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = if (isLandscape) 20.dp else 14.dp,
                    end = if (isLandscape) 20.dp else 14.dp,
                    top = 12.dp,
                    bottom = 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Actor profile header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ActorAvatar(actorName = actorName, photoUrl = profile?.photoUrl, sizeDp = 82)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = actorName,
                                color = Color.White,
                                fontSize = if (isLandscape) 22.sp else 19.sp,
                                fontWeight = FontWeight.Bold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                MetadataPill(
                                    text = "${actorMovies.size} ${if (actorMovies.size == 1) "Movie" else "Movies"}",
                                    icon = Icons.Default.Movie,
                                    iconTint = Color(0xFFFF7AA2),
                                    bgColor = Color(0xFFE91E63).copy(alpha = 0.16f)
                                )
                                MetadataPill(
                                    text = "${actorSeries.size} Series",
                                    icon = Icons.Default.VideoLibrary,
                                    iconTint = Color(0xFF93C5FD),
                                    bgColor = Color(0xFF1E3A8A).copy(alpha = 0.25f)
                                )
                            }
                            if (isLoadingProfile) {
                                CircularProgressIndicator(
                                    color = Color(0xFFE91E63),
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                // Bio (if available from Wikipedia)
                val bio = profile?.bio
                if (!bio.isNullOrBlank()) {
                    item {
                        Text(
                            text = bio,
                            color = Color.LightGray,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            maxLines = 5,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Series section
                if (isSeriesLoading) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(color = Color(0xFFE91E63), strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            Text("Searching series catalog...", color = Color.Gray, fontSize = 12.sp)
                        }
                    }
                } else if (actorSeries.isNotEmpty()) {
                    item {
                        Text(
                            text = "Series (${actorSeries.size})",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    item {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(end = 4.dp)
                        ) {
                            items(actorSeries, key = { "as_${it.seriesId}" }) { s ->
                                Box(modifier = Modifier.width(if (isLandscape) 120.dp else 112.dp)) {
                                    MediaPosterCard(
                                        title = s.name,
                                        posterUrl = s.coverUrl,
                                        rating = s.rating,
                                        isFavorite = favSeries.contains(s.seriesId),
                                        isDownloaded = downloadedSeriesNames.contains(s.name),
                                        activeTransfer = null,
                                        fallbackIcon = Icons.Default.VideoLibrary,
                                        onClick = { onSeriesClick(s) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Movies section
                if (actorMovies.isNotEmpty()) {
                    item {
                        Text(
                            text = "Movies (${actorMovies.size})",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    item {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(end = 4.dp)
                        ) {
                            items(actorMovies, key = { "am_${it.streamId}" }) { m ->
                                Box(modifier = Modifier.width(if (isLandscape) 120.dp else 112.dp)) {
                                    MediaPosterCard(
                                        title = m.name,
                                        posterUrl = m.posterUrl,
                                        rating = m.rating,
                                        isFavorite = favMovies.contains(m.streamId),
                                        isDownloaded = offlineMovieKeys.contains(m.streamId),
                                        activeTransfer = null,
                                        fallbackIcon = Icons.Default.Movie,
                                        onClick = { onMovieClick(m) }
                                    )
                                }
                            }
                        }
                    }
                }

                if (!isSeriesLoading && actorSeries.isEmpty() && actorMovies.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No other titles found for $actorName in this playlist yet.",
                                color = Color.Gray,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}
