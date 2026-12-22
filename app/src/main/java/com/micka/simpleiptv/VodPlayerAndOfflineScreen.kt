package com.micka.simpleiptv

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.media3.ui.TrackSelectionDialogBuilder
import coil.compose.SubcomposeAsyncImage
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
fun VodPlayerScreen(
    request: VodPlaybackRequest,
    sharedPlayer: ExoPlayer,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? android.app.Activity

    val queue = remember(request) { request.queue.ifEmpty { listOf(request) } }
    var currentIndex by remember(request) { mutableIntStateOf(request.currentIndex.coerceIn(0, (queue.size - 1).coerceAtLeast(0))) }
    val activeItem = queue.getOrElse(currentIndex) { request }
    val isOffline = activeItem.uri.startsWith("file://")

    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var volume by remember { mutableFloatStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()) }
    val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).toFloat().coerceAtLeast(1f)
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
            try { context.unregisterReceiver(volumeReceiver) } catch (_: Exception) {}
        }
    }

    var brightness by remember {
        mutableFloatStateOf(activity?.window?.attributes?.screenBrightness?.takeIf { it >= 0 } ?: 0.5f)
    }

    var isPlaying by remember { mutableStateOf(sharedPlayer.isPlaying) }
    var showControls by remember { mutableStateOf(true) }
    var resizeMode by remember { mutableIntStateOf(getSavedResizeMode(context)) }
    var currentPosMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var isSeeking by remember { mutableStateOf(false) }
    var seekSliderMs by remember { mutableFloatStateOf(0f) }

    var isNativeDialogOpen by remember { mutableStateOf(false) }
    var isVolumeActive by remember { mutableStateOf(false) }
    var isBrightnessActive by remember { mutableStateOf(false) }
    val isSliderActive by rememberUpdatedState(isVolumeActive || isBrightnessActive || isSeeking)

    var videoWidth by remember { mutableIntStateOf(0) }
    var videoHeight by remember { mutableIntStateOf(0) }
    var videoFps by remember { mutableFloatStateOf(0f) }

    // Load active media item & restore saved position
    LaunchedEffect(activeItem.uri, activeItem.mediaKey) {
        val mediaItem = MediaItem.Builder()
            .setUri(activeItem.uri)
            .setMediaId(activeItem.uri)
            .build()
        sharedPlayer.setMediaItem(mediaItem)
        sharedPlayer.prepare()
        val savedPos = getVodPosition(context, activeItem.mediaKey)
        val savedDur = getVodDuration(context, activeItem.mediaKey)
        val isAlreadyFinished = savedDur > 0L && savedPos >= (savedDur - 2000L).coerceAtLeast(1L)
        if (savedPos > 1000L && !isAlreadyFinished) {
            sharedPlayer.seekTo(savedPos)
            currentPosMs = savedPos
        } else {
            currentPosMs = 0L
        }
        sharedPlayer.playWhenReady = true
        isPlaying = true
    }

    fun persistPlaybackProgress() {
        val liveDur = sharedPlayer.duration.takeIf { it > 0L && it != C.TIME_UNSET } ?: 0L
        val dur = if (liveDur > 0L) liveDur else durationMs
        val livePos = sharedPlayer.currentPosition.coerceAtLeast(0L)
        val pos = if (sharedPlayer.playbackState == Player.STATE_ENDED && dur > 0L) {
            dur
        } else if (livePos > 0L) {
            livePos
        } else {
            currentPosMs
        }
        if (dur > 0L) {
            saveVodDuration(context, activeItem.mediaKey, dur)
            if (pos > 0L) {
                val clamped = pos.coerceAtMost(dur)
                saveVodPosition(context, activeItem.mediaKey, clamped)
                saveVodLastWatchedAt(context, activeItem.mediaKey, System.currentTimeMillis())
                if (activeItem.mediaKey.startsWith("movie_")) {
                    updateContinueWatchingMovie(context, activeItem.mediaKey.removePrefix("movie_"), clamped, dur)
                }
                if (!activeItem.seriesId.isNullOrBlank()) {
                    markContinueWatchingSeries(context, activeItem.seriesId)
                }
            }
        }
    }

    fun exitPlayer() {
        persistPlaybackProgress()
        onBack()
    }

    // Track play state
    DisposableEffect(sharedPlayer, activeItem.mediaKey) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlayingState: Boolean) {
                isPlaying = isPlayingState
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    val dur = sharedPlayer.duration.takeIf { it > 0L && it != C.TIME_UNSET } ?: durationMs
                    if (dur > 0L) {
                        currentPosMs = dur
                        durationMs = dur
                        saveVodDuration(context, activeItem.mediaKey, dur)
                        saveVodPosition(context, activeItem.mediaKey, dur)
                        saveVodLastWatchedAt(context, activeItem.mediaKey, System.currentTimeMillis())
                        if (activeItem.mediaKey.startsWith("movie_")) {
                            updateContinueWatchingMovie(context, activeItem.mediaKey.removePrefix("movie_"), dur, dur)
                        }
                        if (!activeItem.seriesId.isNullOrBlank()) {
                            markContinueWatchingSeries(context, activeItem.seriesId)
                        }
                    }
                }
            }
        }
        sharedPlayer.addListener(listener)
        onDispose {
            persistPlaybackProgress()
            sharedPlayer.removeListener(listener)
        }
    }

    // Poll playback position, video info, and persist position every 2s
    LaunchedEffect(sharedPlayer, activeItem.mediaKey) {
        var tick = 0
        while (true) {
            val pos = sharedPlayer.currentPosition.coerceAtLeast(0L)
            val dur = sharedPlayer.duration.takeIf { it > 0 && it != C.TIME_UNSET } ?: 0L
            if (!isSeeking && pos > 0L) {
                currentPosMs = pos
            }
            if (dur > 0L) {
                durationMs = dur
            }

            val format = sharedPlayer.videoFormat
            if (format != null) {
                videoWidth = format.width.takeIf { it != -1 } ?: 0
                videoHeight = format.height.takeIf { it != -1 } ?: 0
                videoFps = format.frameRate.takeIf { it != -1f } ?: 0f
            }

            tick++
            if (dur > 0L && (tick == 2 || tick % 4 == 0)) {
                persistPlaybackProgress()
            }
            delay(500.milliseconds)
        }
    }

    LaunchedEffect(showControls, isPlaying, isNativeDialogOpen, isVolumeActive, isBrightnessActive, isSeeking) {
        if (showControls && isPlaying && !isNativeDialogOpen && !isVolumeActive && !isBrightnessActive && !isSeeking) {
            delay(3500.milliseconds)
            showControls = false
        }
    }

    BackHandler(onBack = ::exitPlayer)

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
        abs(zoomAnimatable.value - 1f) > 0.01f ||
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
            zoomAnimatable.animateTo(1f, tween(300, easing = FastOutSlowInEasing))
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
                            val dragDistanceX = abs(change.position.x - startX)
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
                        if (swipeOffsetY.value > 120f) exitPlayer() else scope.launch { swipeOffsetY.animateTo(0f) }
                    }
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { showControls = !showControls }
            .offset { IntOffset(0, swipeOffsetY.value.toInt()) }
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
            update = { view -> view.resizeMode = resizeMode }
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
                    .background(if (isBrightnessActive) Color.Transparent else Color.Black.copy(alpha = 0.58f))
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                // Top bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .alpha(if (isBrightnessActive) 0f else 1f),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(onClick = ::exitPlayer) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = activeItem.title,
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isOffline) {
                                    Box(
                                        modifier = Modifier
                                            .background(Color(0xFF16A34A).copy(alpha = 0.25f), RoundedCornerShape(4.dp))
                                            .border(0.5.dp, Color(0xFF4ADE80), RoundedCornerShape(4.dp))
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        Text("OFFLINE", color = Color(0xFF4ADE80), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            if (activeItem.subtitle.isNotBlank()) {
                                Text(
                                    text = activeItem.subtitle,
                                    color = Color(0xFFE91E63),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    IconButton(onClick = {
                        resizeMode = when (resizeMode) {
                            AspectRatioFrameLayout.RESIZE_MODE_FIT -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                            AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                            else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                        }
                        saveResizeMode(context, resizeMode)
                    }) {
                        Icon(Icons.Default.AspectRatio, contentDescription = "Resize", tint = Color.White)
                    }
                }

                // Left brightness slider
                Column(
                    modifier = Modifier.align(Alignment.CenterStart),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.BrightnessMedium,
                        contentDescription = "Brightness",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp).alpha(if (isBrightnessActive) 0f else 1f)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .height(140.dp)
                            .width(52.dp)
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
                                val lp = activity?.window?.attributes
                                lp?.screenBrightness = it
                                activity?.window?.attributes = lp
                            },
                            valueRange = 0f..1f,
                            modifier = Modifier.requiredWidth(140.dp).rotate(-90f),
                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color(0xFFE91E63))
                        )
                    }
                }

                // Center playback controls
                Row(
                    modifier = Modifier.align(Alignment.Center).alpha(if (isBrightnessActive) 0f else 1f),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (queue.size > 1) {
                        IconButton(
                            onClick = { if (currentIndex > 0) currentIndex-- },
                            enabled = currentIndex > 0,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                Icons.Default.SkipPrevious,
                                contentDescription = "Previous Episode",
                                tint = if (currentIndex > 0) Color.White else Color.White.copy(alpha = 0.3f),
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            val target = (sharedPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                            sharedPlayer.seekTo(target)
                            currentPosMs = target
                        },
                        modifier = Modifier.size(42.dp)
                    ) {
                        Icon(Icons.Default.Replay10, contentDescription = "Rewind 10s", tint = Color.White, modifier = Modifier.size(34.dp))
                    }

                    IconButton(
                        onClick = {
                            if (sharedPlayer.isPlaying) sharedPlayer.pause() else sharedPlayer.play()
                            isPlaying = sharedPlayer.isPlaying
                        },
                        modifier = Modifier.size(60.dp)
                    ) {
                        Icon(
                            if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = Color.White,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    IconButton(
                        onClick = {
                            val maxDur = sharedPlayer.duration.takeIf { it > 0 && it != C.TIME_UNSET } ?: Long.MAX_VALUE
                            val target = (sharedPlayer.currentPosition + 10_000L).coerceAtMost(maxDur)
                            sharedPlayer.seekTo(target)
                            currentPosMs = target
                        },
                        modifier = Modifier.size(42.dp)
                    ) {
                        Icon(Icons.Default.Forward10, contentDescription = "Forward 10s", tint = Color.White, modifier = Modifier.size(34.dp))
                    }

                    if (queue.size > 1) {
                        IconButton(
                            onClick = { if (currentIndex < queue.size - 1) currentIndex++ },
                            enabled = currentIndex < queue.size - 1,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                Icons.Default.SkipNext,
                                contentDescription = "Next Episode",
                                tint = if (currentIndex < queue.size - 1) Color.White else Color.White.copy(alpha = 0.3f),
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                // Right volume slider
                Column(
                    modifier = Modifier.align(Alignment.CenterEnd).alpha(if (isBrightnessActive) 0f else 1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    IconButton(
                        onClick = {
                            if (volume > 0f) {
                                previousVolume = volume
                                volume = 0f
                                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)
                            } else {
                                val restore = if (previousVolume > 0f) previousVolume else maxVolume / 3f
                                volume = restore
                                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, restore.toInt(), 0)
                            }
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            if (volume > 0f) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = "Mute",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .height(140.dp)
                            .width(52.dp)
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
                            modifier = Modifier.requiredWidth(140.dp).rotate(-90f),
                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color(0xFFE91E63))
                        )
                    }
                }

                // Bottom seek bar + track buttons + resolution badges
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .alpha(if (isBrightnessActive) 0f else 1f)
                ) {
                    val displayedPosMs = if (isSeeking) seekSliderMs.toLong() else currentPosMs
                    val maxSlider = durationMs.coerceAtLeast(1L).toFloat()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatDuration(displayedPosMs / 1000L),
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.width(50.dp)
                        )
                        Slider(
                            value = displayedPosMs.toFloat().coerceIn(0f, maxSlider),
                            onValueChange = {
                                isSeeking = true
                                seekSliderMs = it
                            },
                            onValueChangeFinished = {
                                sharedPlayer.seekTo(seekSliderMs.toLong())
                                currentPosMs = seekSliderMs.toLong()
                                isSeeking = false
                            },
                            valueRange = 0f..maxSlider,
                            enabled = durationMs > 0L,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color(0xFFE91E63),
                                inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                            )
                        )
                        Text(
                            text = if (durationMs > 0L) formatDuration(durationMs / 1000L) else "--:--",
                            color = Color.Gray,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.width(52.dp).padding(start = 6.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (videoWidth > 0 && videoHeight > 0) {
                                val badge = when {
                                    videoHeight >= 2160 -> "4K"
                                    videoHeight >= 1440 -> "2K"
                                    videoHeight >= 1080 -> "FHD"
                                    videoHeight >= 720 -> "HD"
                                    else -> "SD"
                                }
                                Box(
                                    modifier = Modifier
                                        .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(badge, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                                Text("${videoWidth}x${videoHeight}", color = Color.LightGray, fontSize = 10.sp)
                                if (videoFps > 0f) {
                                    Text("${videoFps.toInt()} FPS", color = Color.LightGray, fontSize = 10.sp)
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                val dialog = TrackSelectionDialogBuilder(context, "Subtitles", sharedPlayer, C.TRACK_TYPE_TEXT)
                                    .setTheme(android.R.style.Theme_DeviceDefault_Dialog)
                                    .setShowDisableOption(true)
                                    .build()
                                isNativeDialogOpen = true
                                dialog.setOnDismissListener { isNativeDialogOpen = false }
                                dialog.show()
                            }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Default.Subtitles, contentDescription = "Subtitles", tint = Color.White)
                            }
                            IconButton(onClick = {
                                val dialog = TrackSelectionDialogBuilder(context, "Audio Track", sharedPlayer, C.TRACK_TYPE_AUDIO)
                                    .setTheme(android.R.style.Theme_DeviceDefault_Dialog)
                                    .build()
                                isNativeDialogOpen = true
                                dialog.setOnDismissListener { isNativeDialogOpen = false }
                                dialog.show()
                            }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Default.Audiotrack, contentDescription = "Audio Track", tint = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OfflineLibraryScreen(
    onBack: () -> Unit,
    onPlayOffline: (VodPlaybackRequest) -> Unit,
    playlistIdFilter: String? = null
) {
    val context = LocalContext.current
    val bgColorSetting = getSetting(context, "BG_COLOR", "DARK")
    val rootBgColor = if (bgColorSetting == "BLACK") Color.Black else Color(0xFF070B14)

    val allLibrary by MediaTransferManager.offlineLibrary.collectAsState()
    val allTransfers by MediaTransferManager.activeTransfers.collectAsState()

    val library = remember(allLibrary, playlistIdFilter) {
        if (playlistIdFilter == null) allLibrary else allLibrary.filter { it.playlistId == playlistIdFilter }
    }
    val transfers = remember(allTransfers, playlistIdFilter) {
        if (playlistIdFilter == null) allTransfers else allTransfers.filterValues { it.playlistId == playlistIdFilter }
    }

    var filterType by remember { mutableStateOf("ALL") }
    var pendingDelete by remember { mutableStateOf<OfflineMediaItem?>(null) }

    val filteredItems = remember(library, filterType) {
        when (filterType) {
            "ALL" -> library
            else -> library.filter { it.type == filterType }
        }
    }

    val totalBytes = remember(library) { library.sumOf { it.sizeBytes } }

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(rootBgColor)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.size(20.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White, modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text("Library", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Text("${library.size} items • ${formatFileSize(totalBytes)}", color = Color.Gray, fontSize = 10.sp)
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Filter chips
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val chips = listOf(
                "ALL" to "All (${library.size})",
                "RECORDING" to "Recordings (${library.count { it.type == "RECORDING" }})",
                "MOVIE" to "Movies (${library.count { it.type == "MOVIE" }})",
                "EPISODE" to "Series (${library.count { it.type == "EPISODE" }})"
            )
            chips.forEach { (key, label) ->
                val isSelected = filterType == key
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) Color(0xFFE91E63) else Color.White.copy(alpha = 0.08f))
                        .clickable { filterType = key }
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(label, color = Color.White, fontSize = 10.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Active transfers section
            if (transfers.isNotEmpty()) {
                item {
                    Text("Active Transfers", color = Color(0xFFFACC15), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                }
                items(transfers.values.toList(), key = { "tr_${it.id}" }) { tr ->
                    val statusColor = when {
                        tr.isRecording -> Color(0xFFEF4444)
                        tr.isQueued -> Color(0xFF94A3B8)
                        tr.isPaused -> Color(0xFFFACC15)
                        else -> Color(0xFF38BDF8)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, statusColor.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (tr.isRecording) Icons.Default.FiberManualRecord else Icons.Default.DownloadDone,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tr.title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val detail = when {
                                tr.isRecording -> "REC ${formatDuration(tr.elapsedSec)} • ${formatFileSize(tr.bytesWritten)}"
                                tr.isQueued -> "Queued"
                                tr.totalBytes > 0 -> {
                                    val pct = ((tr.bytesWritten * 100f) / tr.totalBytes).toInt().coerceIn(0, 100)
                                    val prefix = if (tr.isPaused) "Paused • " else ""
                                    "$prefix$pct% • ${formatFileSize(tr.bytesWritten)} / ${formatFileSize(tr.totalBytes)}"
                                }
                                else -> {
                                    val prefix = if (tr.isPaused) "Paused • " else ""
                                    "$prefix${formatFileSize(tr.bytesWritten)}"
                                }
                            }
                            Text(detail, color = if (tr.isPaused) Color(0xFFFACC15) else if (tr.isQueued) Color(0xFF94A3B8) else Color.LightGray, fontSize = 10.sp)
                            if (!tr.isRecording && !tr.isQueued) {
                                Spacer(modifier = Modifier.height(4.dp))
                                if (tr.totalBytes > 0) {
                                    LinearProgressIndicator(
                                        progress = { (tr.bytesWritten.toFloat() / tr.totalBytes.toFloat()).coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)),
                                        color = statusColor,
                                        trackColor = Color.White.copy(alpha = 0.1f)
                                    )
                                } else if (!tr.isPaused) {
                                    LinearProgressIndicator(
                                        modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)),
                                        color = statusColor,
                                        trackColor = Color.White.copy(alpha = 0.1f)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(Color.White.copy(alpha = 0.1f))
                                    )
                                }
                            }
                        }
                        if (!tr.isRecording && !tr.isQueued) {
                            IconButton(
                                onClick = {
                                    if (tr.isPaused) MediaTransferManager.resumeDownload(context, tr.sourceKey)
                                    else MediaTransferManager.pauseDownload(tr.sourceKey)
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    if (tr.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                    contentDescription = if (tr.isPaused) "Resume" else "Pause",
                                    tint = if (tr.isPaused) Color(0xFF4ADE80) else Color(0xFFFACC15),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = { MediaTransferManager.cancelTransfer(tr.sourceKey) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                if (tr.isRecording) Icons.Default.Stop else Icons.Default.Close,
                                contentDescription = if (tr.isRecording) "Stop" else "Cancel",
                                tint = Color(0xFFEF4444),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(6.dp)) }
            }

            if (filteredItems.isEmpty() && transfers.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.DownloadDone, null, tint = Color.Gray, modifier = Modifier.size(40.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("No offline items yet.", color = Color.Gray, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Record Live TV or download Movies/Series to watch offline.", color = Color.Gray.copy(alpha = 0.7f), fontSize = 11.sp)
                        }
                    }
                }
            } else {
                items(filteredItems, key = { it.id }) { item ->
                    val typeIcon = when (item.type) {
                        "RECORDING" -> Icons.Default.Tv
                        "MOVIE" -> Icons.Default.Movie
                        else -> Icons.Default.VideoLibrary
                    }
                    val mediaKey = when (item.type) {
                        "MOVIE" -> if (item.sourceKey.isNotBlank()) "movie_${item.sourceKey}" else "offline_${item.id}"
                        "EPISODE" -> if (item.sourceKey.isNotBlank()) "ep_${item.sourceKey}" else "offline_${item.id}"
                        else -> "offline_${item.id}"
                    }
                    val watchedMs = getVodPosition(context, mediaKey)
                    val totalMs = getVodDuration(context, mediaKey).takeIf { it > 0L } ?: (item.durationSec * 1000L)
                    val watchedSec = watchedMs / 1000L
                    val totalSec = totalMs / 1000L
                    val progressFraction = if (totalMs > 0L) (watchedMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f) else 0f

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .clickable {
                                val fileUri = Uri.fromFile(File(item.filePath)).toString()
                                onPlayOffline(
                                    VodPlaybackRequest(
                                        title = item.title,
                                        subtitle = item.subtitle,
                                        uri = fileUri,
                                        mediaKey = mediaKey,
                                        posterUrl = item.posterUrl,
                                        returnScreen = "OFFLINE_LIBRARY"
                                    )
                                )
                            }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().height(72.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .aspectRatio(1f)
                                    .background(Color(0xFF151C2C)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!item.posterUrl.isNullOrBlank()) {
                                    SubcomposeAsyncImage(
                                        model = item.posterUrl,
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize(),
                                        error = { Icon(typeIcon, null, tint = Color.Gray, modifier = Modifier.size(24.dp)) }
                                    )
                                } else {
                                    Icon(typeIcon, null, tint = Color(0xFFE91E63), modifier = Modifier.size(24.dp))
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
                            ) {
                                Text(item.title, color = Color.White, fontSize = 12.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (item.subtitle.isNotBlank()) {
                                    Text(item.subtitle, color = Color(0xFFE91E63), fontSize = 10.sp, lineHeight = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                val meta = buildList {
                                    add(formatUniversalDateTime(item.createdAtMs))
                                    add(formatFileSize(item.sizeBytes))
                                }.joinToString(" • ")
                                Text(meta, color = Color.LightGray.copy(alpha = 0.75f), fontSize = 9.sp, lineHeight = 11.sp, maxLines = 1)
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .padding(end = 8.dp, top = 6.dp, bottom = 6.dp),
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                IconButton(
                                    onClick = { pendingDelete = item },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                                }
                                Text(
                                    text = "(${formatDuration(watchedSec)}/${if (totalSec > 0L) formatDuration(totalSec) else "--:--"})",
                                    color = Color.LightGray,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        if (progressFraction > 0f) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth(progressFraction)
                                    .height(2.5.dp)
                                    .background(Color(0xFFE91E63))
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = Color(0xFF1E2330),
            title = { Text("Delete Offline Item?", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold) },
            text = { Text("Delete \"${item.title}\" (${formatFileSize(item.sizeBytes)}) from this device?", color = Color.LightGray, fontSize = 12.sp) },
            confirmButton = {
                TextButton(onClick = {
                    MediaTransferManager.deleteOfflineItem(context, item.id)
                    pendingDelete = null
                }) { Text("Delete", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel", color = Color.Gray) }
            }
        )
    }
}
