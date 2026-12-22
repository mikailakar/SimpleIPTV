package com.micka.simpleiptv

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Battery1Bar
import androidx.compose.material.icons.filled.Battery3Bar
import androidx.compose.material.icons.filled.Battery5Bar
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.net.URL

@Composable
fun PlaylistTopHeader(
    activeTab: String, // "LIVE", "MOVIES", "SERIES"
    onTabSelected: (String) -> Unit,
    onBackToPlaylists: () -> Unit,
    onSettingsClick: () -> Unit,
    onExitApp: () -> Unit = {},
    activeRecording: ActiveTransfer? = null,
    onStopRecordingClick: (() -> Unit)? = null,
    onDownloadsClick: (() -> Unit)? = null,
    hasActiveDownload: Boolean = false
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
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
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp)
            .height(22.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Back button + 3 tabs (Live, Movies, Series)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(
                onClick = onBackToPlaylists,
                modifier = Modifier.size(20.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to Playlists",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.width(if (isLandscape) 6.dp else 2.dp))

            val tabs = listOf("LIVE" to "Live", "MOVIES" to "Movies", "SERIES" to "Series")
            tabs.forEach { (key, label) ->
                val isSelected = activeTab == key
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable { onTabSelected(key) }
                        .padding(horizontal = if (isLandscape) 8.dp else 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = label,
                        fontSize = if (isLandscape) 11.sp else 10.sp,
                        lineHeight = if (isLandscape) 12.sp else 11.sp,
                        style = compactStyle,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) Color.White else Color.Gray,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Box(
                        modifier = Modifier
                            .width(if (isLandscape) 26.dp else 20.dp)
                            .height(1.5.dp)
                            .background(if (isSelected) Color(0xFFE91E63) else Color.Transparent, RoundedCornerShape(1.dp))
                    )
                }
            }
        }

        // Right: Active REC badge (optional) + Universal Time + Battery % + Settings button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isLandscape) 8.dp else 4.dp)
        ) {
            if (activeRecording != null) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFEF4444).copy(alpha = 0.2f))
                        .border(1.dp, Color(0xFFEF4444), RoundedCornerShape(10.dp))
                        .clickable { onStopRecordingClick?.invoke() }
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.FiberManualRecord,
                        contentDescription = "Recording",
                        tint = Color(0xFFEF4444),
                        modifier = Modifier.size(8.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = formatDuration(activeRecording.elapsedSec),
                        color = Color(0xFFFCA5A5),
                        fontSize = 8.sp,
                        lineHeight = 9.sp,
                        style = compactStyle,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            if (onDownloadsClick != null) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDownloadsClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.DownloadForOffline,
                        contentDescription = "Library",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                    if (hasActiveDownload) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(1.dp)
                                .size(5.dp)
                                .background(Color(0xFF4ADE80), CircleShape)
                        )
                    }
                }
            }

            Text(
                text = currentTime,
                fontSize = if (isLandscape) 9.sp else 8.sp,
                lineHeight = if (isLandscape) 10.sp else 9.sp,
                style = compactStyle,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = batteryIcon,
                    contentDescription = "Battery",
                    tint = batteryColor,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = "$batteryPct%",
                    fontSize = if (isLandscape) 9.sp else 8.sp,
                    lineHeight = if (isLandscape) 10.sp else 9.sp,
                    style = compactStyle,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1
                )
            }

            IconButton(
                onClick = onSettingsClick,
                modifier = Modifier.size(20.dp)
            ) {
                Icon(
                    Icons.Default.Settings,
                    contentDescription = "Settings",
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
            }

            IconButton(
                onClick = onExitApp,
                modifier = Modifier.size(20.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ExitToApp,
                    contentDescription = "Exit App",
                    tint = Color(0xFFE91E63),
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
fun PlaylistInfoCard(
    playlist: Playlist?,
    accountInfo: PlaylistAccountInfo?,
    isLoading: Boolean,
    liveCount: Int,
    moviesCount: Int?,
    seriesCount: Int?
) {
    if (playlist == null) return
    val context = LocalContext.current
    var showDetailsDialog by remember { mutableStateOf(false) }

    // Same row style as the other settings; clicking opens the full details popup
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { showDetailsDialog = true }
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = playlist.name,
            color = Color.White,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = playlist.type,
                color = Color.Gray,
                fontSize = 10.sp
            )

            if (accountInfo != null) {
                val isActive = accountInfo.status.equals("Active", ignoreCase = true)
                val isExpired = accountInfo.status.equals("Expired", ignoreCase = true)
                val badgeColor = when {
                    isActive -> Color(0xFF22C55E)
                    isExpired -> Color(0xFFEF4444)
                    else -> Color(0xFFFACC15)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(5.dp).background(badgeColor, CircleShape))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = accountInfo.status,
                        color = badgeColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else if (isLoading && playlist.type == "XTREAM") {
                CircularProgressIndicator(
                    color = Color(0xFFE91E63),
                    modifier = Modifier.size(12.dp),
                    strokeWidth = 1.5.dp
                )
            }
        }
    }
    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.1f)))

    if (showDetailsDialog) {
        val configuration = LocalConfiguration.current
        val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

        Dialog(
            onDismissRequest = { showDetailsDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(if (isLandscape) 0.55f else 0.88f)
                    .padding(vertical = 8.dp),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF1E1E2A)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    // Fixed header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = playlist.name,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(playlist.type, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.1f)))
                    Spacer(modifier = Modifier.height(6.dp))

                    // Scrollable middle content so Close is always 100% visible
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (playlist.type == "XTREAM") {
                            if (isLoading && accountInfo == null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = Color(0xFFE91E63),
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Loading playlist info...", color = Color.Gray, fontSize = 11.sp)
                                }
                            } else if (accountInfo != null) {
                                val startText = accountInfo.createdAt?.let { formatUniversalDateTime(it * 1000L) } ?: "N/A"
                                val endText = accountInfo.expDate?.let { expSec ->
                                    val expMs = expSec * 1000L
                                    val diffDays = ((expMs - System.currentTimeMillis()) / (1000L * 60L * 60L * 24L))
                                    val suffix = when {
                                        expMs < System.currentTimeMillis() -> "Expired"
                                        diffDays == 0L -> "<1d left"
                                        else -> "${diffDays}d left"
                                    }
                                    "${formatUniversalDateTime(expMs)} ($suffix)"
                                } ?: "Unlimited"

                                val serverDisplay = accountInfo.serverUrl.ifBlank {
                                    try { URL(playlist.url).host } catch (_: Exception) { playlist.url }
                                }

                                InfoRow("Status", accountInfo.status)
                                InfoRow("Start Date", startText)
                                InfoRow("End Date", endText)
                                InfoRow("Connections", "${accountInfo.activeCons} / ${accountInfo.maxConnections}")
                                InfoRow("Account Type", if (accountInfo.isTrial) "Trial" else "Standard")
                                InfoRow("Username", accountInfo.username)
                                InfoRow("Server", serverDisplay)
                                if (accountInfo.timezone.isNotBlank()) {
                                    InfoRow("Timezone", accountInfo.timezone)
                                }
                                if (accountInfo.allowedFormats.isNotEmpty()) {
                                    InfoRow("Formats", accountInfo.allowedFormats.joinToString(", "))
                                }
                            } else {
                                Text("Could not retrieve account details.", color = Color.Gray, fontSize = 11.sp)
                            }
                        } else {
                            val prefs = context.getSharedPreferences("IPTV_PREFS", android.content.Context.MODE_PRIVATE)
                            val lastParse = prefs.getLong("LAST_PARSE_${playlist.id}", 0L)
                            val host = try { URL(playlist.url).host } catch (_: Exception) { playlist.url }
                            InfoRow("Source", host)
                            if (lastParse > 0L) {
                                InfoRow("Last Updated", formatUniversalDateTime(lastParse))
                            }
                        }

                        val contentParts = buildList {
                            add("Live: $liveCount")
                            if (moviesCount != null) add("Movies: $moviesCount")
                            if (seriesCount != null) add("Series: $seriesCount")
                        }.joinToString("  •  ")
                        InfoRow("Content", contentParts)
                    }

                    // Fixed bottom Close button (always 100% visible, minimal padding)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = "Close",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE91E63),
                            modifier = Modifier.clickable { showDetailsDialog = false }.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = Color.Gray,
            fontSize = 11.sp
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
