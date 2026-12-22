package com.micka.simpleiptv

import android.content.Context
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

object MediaTransferManager {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val metadataLock = Any()

    private val _activeTransfers = MutableStateFlow<Map<String, ActiveTransfer>>(emptyMap())
    val activeTransfers: StateFlow<Map<String, ActiveTransfer>> = _activeTransfers.asStateFlow()

    private val _offlineLibrary = MutableStateFlow<List<OfflineMediaItem>>(emptyList())
    val offlineLibrary: StateFlow<List<OfflineMediaItem>> = _offlineLibrary.asStateFlow()

    private data class DownloadSpec(
        val transferId: String,
        val playlistId: String,
        val type: String,
        val sourceKey: String,
        val title: String,
        val subtitle: String,
        val streamUrl: String,
        val extension: String,
        val posterUrl: String?,
        val startMs: Long,
        val targetDir: File,
        val baseName: String,
        val finalFile: File,
        val partFile: File,
        val isHlsUrl: Boolean,
        @Volatile var hlsCompletedSegments: Int = 0,
        @Volatile var knownTotalBytes: Long = -1L
    )

    data class DownloadRequest(
        val playlistId: String,
        val type: String,
        val sourceKey: String,
        val title: String,
        val subtitle: String,
        val streamUrl: String,
        val extension: String,
        val posterUrl: String?
    )

    private val jobs = ConcurrentHashMap<String, Job>()
    private val stopFlags = ConcurrentHashMap<String, AtomicBoolean>()
    private val pauseFlags = ConcurrentHashMap<String, AtomicBoolean>()
    private val downloadSpecs = ConcurrentHashMap<String, DownloadSpec>()
    private val queueLock = Any()
    private val downloadQueue = ArrayDeque<DownloadSpec>()
    @Volatile
    private var appContextRef: Context? = null

    @Volatile
    private var initialized = false

    private fun getBaseDir(context: Context): File {
        val root = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.filesDir
        return File(root, "SimpleIPTV").apply { if (!exists()) mkdirs() }
    }

    private fun getSubDir(context: Context, name: String): File {
        return File(getBaseDir(context), name).apply { if (!exists()) mkdirs() }
    }

    private fun getMetadataFile(context: Context): File {
        return File(getBaseDir(context), "offline_library.json")
    }

    private fun sanitizeFileName(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9._-]"), "_").trim('_')
        return cleaned.take(60).ifBlank { "media" }
    }

    private fun showToast(context: Context, message: String) {
        val appCtx = context.applicationContext
        mainHandler.post {
            Toast.makeText(appCtx, message, Toast.LENGTH_SHORT).show()
        }
    }

    fun init(context: Context) {
        if (appContextRef == null) {
            appContextRef = context.applicationContext
        }
        if (initialized) return
        synchronized(metadataLock) {
            if (initialized) return
            val file = getMetadataFile(context.applicationContext)
            val loaded = mutableListOf<OfflineMediaItem>()
            if (file.exists()) {
                try {
                    val arr = JSONArray(file.readText(Charsets.UTF_8))
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val filePath = obj.optString("filePath", "")
                        if (filePath.isBlank() || !File(filePath).exists()) continue
                        val actualSize = File(filePath).length()
                        loaded.add(
                            OfflineMediaItem(
                                id = obj.optString("id", UUID.randomUUID().toString()),
                                type = obj.optString("type", "MOVIE"),
                                playlistId = obj.optString("playlistId", ""),
                                title = obj.optString("title", "Untitled"),
                                subtitle = obj.optString("subtitle", ""),
                                filePath = filePath,
                                posterUrl = obj.optString("posterUrl", "").takeIf { it.isNotBlank() && it != "null" },
                                createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis()),
                                durationSec = obj.optLong("durationSec", 0L),
                                sizeBytes = if (actualSize > 0L) actualSize else obj.optLong("sizeBytes", 0L),
                                sourceKey = obj.optString("sourceKey", "")
                            )
                        )
                    }
                } catch (e: Exception) {
                    Log.e("IPTV_TRANSFER", "Failed loading offline library", e)
                }
            }
            _offlineLibrary.value = loaded.sortedByDescending { it.createdAtMs }
            saveLibraryLocked(context.applicationContext, _offlineLibrary.value)
            initialized = true
        }
    }

    private fun saveLibraryLocked(context: Context, items: List<OfflineMediaItem>) {
        try {
            val arr = JSONArray()
            items.forEach { item ->
                val obj = JSONObject()
                obj.put("id", item.id)
                obj.put("type", item.type)
                obj.put("playlistId", item.playlistId)
                obj.put("title", item.title)
                obj.put("subtitle", item.subtitle)
                obj.put("filePath", item.filePath)
                obj.put("posterUrl", item.posterUrl ?: JSONObject.NULL)
                obj.put("createdAtMs", item.createdAtMs)
                obj.put("durationSec", item.durationSec)
                obj.put("sizeBytes", item.sizeBytes)
                obj.put("sourceKey", item.sourceKey)
                arr.put(obj)
            }
            getMetadataFile(context.applicationContext).writeText(arr.toString(2), Charsets.UTF_8)
        } catch (e: Exception) {
            Log.e("IPTV_TRANSFER", "Failed saving offline library", e)
        }
    }

    private fun addOfflineItem(context: Context, item: OfflineMediaItem) {
        synchronized(metadataLock) {
            val updated = listOf(item) + _offlineLibrary.value.filter { it.id != item.id }
            _offlineLibrary.value = updated
            saveLibraryLocked(context.applicationContext, updated)
        }
    }

    fun findOfflineItem(sourceKey: String): OfflineMediaItem? {
        return _offlineLibrary.value.firstOrNull { it.sourceKey == sourceKey && File(it.filePath).exists() }
    }

    fun deleteOfflineItem(context: Context, itemId: String) {
        val appCtx = context.applicationContext
        init(appCtx)
        synchronized(metadataLock) {
            val target = _offlineLibrary.value.firstOrNull { it.id == itemId }
            if (target != null) {
                try {
                    val f = File(target.filePath)
                    if (f.exists()) f.delete()
                } catch (e: Exception) {
                    Log.e("IPTV_TRANSFER", "Failed deleting file", e)
                }
                val updated = _offlineLibrary.value.filter { it.id != itemId }
                _offlineLibrary.value = updated
                saveLibraryLocked(appCtx, updated)
                showToast(appCtx, "Deleted: ${target.title}")
            }
        }
    }

    private fun putTransfer(transfer: ActiveTransfer) {
        val mutable = _activeTransfers.value.toMutableMap()
        mutable[transfer.sourceKey] = transfer
        _activeTransfers.value = mutable
    }

    private fun updateTransfer(sourceKey: String, transform: (ActiveTransfer) -> ActiveTransfer) {
        val current = _activeTransfers.value[sourceKey] ?: return
        val mutable = _activeTransfers.value.toMutableMap()
        mutable[sourceKey] = transform(current)
        _activeTransfers.value = mutable
    }

    private fun removeTransfer(sourceKey: String) {
        val mutable = _activeTransfers.value.toMutableMap()
        mutable.remove(sourceKey)
        _activeTransfers.value = mutable
    }

    // --- LIVE TV RECORDING ---

    fun startRecording(context: Context, playlistId: String, channel: Channel) {
        val appCtx = context.applicationContext
        init(appCtx)
        val sourceKey = channel.name
        if (_activeTransfers.value.containsKey(sourceKey)) {
            showToast(appCtx, "Already recording ${channel.name}")
            return
        }

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "${sanitizeFileName(channel.name)}_$timestamp.ts"
        val outputFile = File(getSubDir(appCtx, "Recordings"), fileName)
        val transferId = UUID.randomUUID().toString()
        val stopFlag = AtomicBoolean(false)
        stopFlags[sourceKey] = stopFlag

        putTransfer(
            ActiveTransfer(
                id = transferId,
                sourceKey = sourceKey,
                type = "RECORDING",
                title = channel.name,
                subtitle = channel.category,
                bytesWritten = 0L,
                totalBytes = -1L,
                elapsedSec = 0L,
                isRecording = true,
                playlistId = playlistId
            )
        )
        showToast(appCtx, "Recording started: ${channel.name}")

        val startMs = System.currentTimeMillis()
        val job = scope.launch {
            val tickerJob = launch {
                while (isActive && !stopFlag.get()) {
                    delay(1.seconds)
                    val elapsed = (System.currentTimeMillis() - startMs) / 1000L
                    updateTransfer(sourceKey) { it.copy(elapsedSec = elapsed) }
                }
            }

            var fos: FileOutputStream? = null
            try {
                val urlLower = channel.streamUrl.lowercase(Locale.US)
                val looksLikeHls = urlLower.substringBefore("?").endsWith(".m3u8")

                if (looksLikeHls) {
                    recordHlsStream(channel.streamUrl, outputFile, stopFlag) { bytes ->
                        updateTransfer(sourceKey) { it.copy(bytesWritten = bytes) }
                    }
                } else {
                    val conn = openHttpConnection(channel.streamUrl, connectTimeoutMs = 15000, readTimeoutMs = 30000)
                    try {
                        val contentType = conn.contentType?.lowercase(Locale.US) ?: ""
                        val finalUrl = conn.url.toString()
                        val input = conn.inputStream

                        val peekBuf = ByteArray(16)
                        val peekLen = input.read(peekBuf)
                        if (peekLen > 0) {
                            val headerStr = String(peekBuf, 0, peekLen, Charsets.UTF_8).trimStart()
                            val isM3u = contentType.contains("mpegurl") ||
                                finalUrl.lowercase(Locale.US).substringBefore("?").endsWith(".m3u8") ||
                                headerStr.startsWith("#EXTM3U")

                            if (isM3u) {
                                conn.disconnect()
                                recordHlsStream(finalUrl, outputFile, stopFlag) { bytes ->
                                    updateTransfer(sourceKey) { it.copy(bytesWritten = bytes) }
                                }
                            } else {
                                fos = FileOutputStream(outputFile)
                                fos.write(peekBuf, 0, peekLen)
                                var totalWritten = peekLen.toLong()
                                var lastUpdate = System.currentTimeMillis()
                                val buffer = ByteArray(16 * 1024)
                                while (!stopFlag.get() && isActive) {
                                    val read = input.read(buffer)
                                    if (read == -1) break
                                    fos.write(buffer, 0, read)
                                    totalWritten += read
                                    val now = System.currentTimeMillis()
                                    if (now - lastUpdate >= 250L) {
                                        lastUpdate = now
                                        val writtenSnapshot = totalWritten
                                        updateTransfer(sourceKey) { it.copy(bytesWritten = writtenSnapshot) }
                                    }
                                }
                                fos.flush()
                            }
                        }
                    } finally {
                        try { fos?.close() } catch (_: Exception) {}
                        fos = null
                        conn.disconnect()
                    }
                }
            } catch (e: CancellationException) {
                // Gracefully finalize whatever was recorded
            } catch (e: Exception) {
                Log.e("IPTV_TRANSFER", "Recording error for ${channel.name}", e)
                if (!stopFlag.get()) {
                    showToast(appCtx, "Recording error: ${e.message ?: "Stream failed"}")
                }
            } finally {
                try { fos?.flush() } catch (_: Exception) {}
                try { fos?.close() } catch (_: Exception) {}
                tickerJob.cancel()
                val elapsedSec = ((System.currentTimeMillis() - startMs) / 1000L).coerceAtLeast(1L)
                stopFlags.remove(sourceKey)
                jobs.remove(sourceKey)
                removeTransfer(sourceKey)

                val savedSize = if (outputFile.exists()) outputFile.length() else 0L
                if (savedSize > 0L) {
                    addOfflineItem(
                        appCtx,
                        OfflineMediaItem(
                            id = transferId,
                            type = "RECORDING",
                            playlistId = playlistId,
                            title = channel.name,
                            subtitle = channel.category,
                            filePath = outputFile.absolutePath,
                            posterUrl = channel.logoUrl,
                            createdAtMs = startMs,
                            durationSec = elapsedSec,
                            sizeBytes = savedSize,
                            sourceKey = sourceKey
                        )
                    )
                    showToast(appCtx, "Recording saved: ${channel.name} (${formatFileSize(savedSize)})")
                } else {
                    if (outputFile.exists()) outputFile.delete()
                    if (!stopFlag.get()) {
                        showToast(appCtx, "No data recorded for ${channel.name}")
                    }
                }
            }
        }
        jobs[sourceKey] = job
    }

    private fun resolveHlsMediaPlaylistUrl(playlistUrl: String, text: String): String {
        val lines = text.lines()
        var pickNext = false
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue
            if (trimmed.startsWith("#EXT-X-STREAM-INF")) {
                pickNext = true
            } else if (pickNext && !trimmed.startsWith("#")) {
                return URL(URL(playlistUrl), trimmed).toString()
            }
        }
        return playlistUrl
    }

    private fun fetchUrlTextSync(urlStr: String): Pair<String, String> {
        val conn = openHttpConnection(urlStr, connectTimeoutMs = 15000, readTimeoutMs = 20000)
        try {
            val finalUrl = conn.url.toString()
            val text = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            return finalUrl to text
        } finally {
            conn.disconnect()
        }
    }

    private suspend fun recordHlsStream(
        initialUrl: String,
        outputFile: File,
        stopFlag: AtomicBoolean,
        onProgress: (Long) -> Unit
    ) {
        val (firstFinalUrl, firstText) = fetchUrlTextSync(initialUrl)
        val mediaPlaylistUrl = if (firstText.contains("#EXT-X-STREAM-INF")) {
            resolveHlsMediaPlaylistUrl(firstFinalUrl, firstText)
        } else {
            firstFinalUrl
        }

        val seenSegments = LinkedHashSet<String>()
        var totalWritten = 0L

        FileOutputStream(outputFile).use { fos ->
            while (!stopFlag.get()) {
                val (resolvedUrl, manifest) = fetchUrlTextSync(mediaPlaylistUrl)
                val base = URL(resolvedUrl)
                val segments = manifest.lines()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() && !it.startsWith("#") }
                    .map { URL(base, it).toString() }

                var downloadedAny = false
                for (segUrl in segments) {
                    if (stopFlag.get()) break
                    if (seenSegments.contains(segUrl)) continue
                    seenSegments.add(segUrl)
                    downloadedAny = true

                    val segConn = openHttpConnection(segUrl, connectTimeoutMs = 15000, readTimeoutMs = 20000)
                    try {
                        val segBytes = segConn.inputStream.use { it.readBytes() }
                        fos.write(segBytes)
                        totalWritten += segBytes.size
                        onProgress(totalWritten)
                    } finally {
                        segConn.disconnect()
                    }
                }

                // Prevent unbounded growth of seenSegments on very long recordings
                if (seenSegments.size > 500) {
                    val iter = seenSegments.iterator()
                    repeat(250) {
                        if (iter.hasNext()) {
                            iter.next()
                            iter.remove()
                        }
                    }
                }

                if (manifest.contains("#EXT-X-ENDLIST")) break
                delay(if (downloadedAny) 1500.milliseconds else 2.seconds)
            }
            fos.flush()
        }
    }

    fun stopRecording(sourceKey: String) {
        stopFlags[sourceKey]?.set(true)
    }

    fun stopAllRecordings() {
        _activeTransfers.value.values
            .filter { it.isRecording }
            .forEach { stopFlags[it.sourceKey]?.set(true) }
    }

    // --- MOVIE / SERIES OFFLINE DOWNLOAD ---

    fun startDownload(
        context: Context,
        playlistId: String,
        type: String, // "MOVIE" or "EPISODE"
        sourceKey: String,
        title: String,
        subtitle: String,
        streamUrl: String,
        extension: String,
        posterUrl: String?
    ) {
        val appCtx = context.applicationContext
        init(appCtx)
        if (_activeTransfers.value.containsKey(sourceKey)) {
            showToast(appCtx, "Already in download queue: $title")
            return
        }
        if (findOfflineItem(sourceKey) != null) {
            showToast(appCtx, "Already downloaded: $title")
            return
        }

        val spec = createDownloadSpec(appCtx, playlistId, type, sourceKey, title, subtitle, streamUrl, extension, posterUrl)
        synchronized(queueLock) {
            downloadSpecs[sourceKey] = spec
            downloadQueue.addLast(spec)
            putTransfer(
                ActiveTransfer(
                    id = spec.transferId,
                    sourceKey = sourceKey,
                    type = type,
                    title = title,
                    subtitle = subtitle,
                    bytesWritten = 0L,
                    totalBytes = -1L,
                    elapsedSec = 0L,
                    isRecording = false,
                    isPaused = false,
                    isQueued = true,
                    playlistId = playlistId
                )
            )
        }
        val startedNow = startNextQueuedIfIdle(appCtx)
        if (startedNow) {
            showToast(appCtx, "Downloading: $title")
        } else {
            showToast(appCtx, "Queued: $title")
        }
    }

    private fun createDownloadSpec(
        appCtx: Context,
        playlistId: String,
        type: String,
        sourceKey: String,
        title: String,
        subtitle: String,
        streamUrl: String,
        extension: String,
        posterUrl: String?
    ): DownloadSpec {
        val subDirName = if (type == "MOVIE") "Movies" else "Series"
        val cleanExt = extension.trim().lowercase(Locale.US).ifBlank { "mp4" }
        val isHlsUrl = streamUrl.lowercase(Locale.US).substringBefore("?").endsWith(".m3u8")
        val finalExt = if (isHlsUrl) "ts" else cleanExt
        val baseName = "${sanitizeFileName(title)}_${sourceKey.hashCode()}"
        val targetDir = getSubDir(appCtx, subDirName)
        val finalFile = File(targetDir, "$baseName.$finalExt")
        val partFile = File(targetDir, "$baseName.$finalExt.part")

        return DownloadSpec(
            transferId = UUID.randomUUID().toString(),
            playlistId = playlistId,
            type = type,
            sourceKey = sourceKey,
            title = title,
            subtitle = subtitle,
            streamUrl = streamUrl,
            extension = cleanExt,
            posterUrl = posterUrl,
            startMs = System.currentTimeMillis(),
            targetDir = targetDir,
            baseName = baseName,
            finalFile = finalFile,
            partFile = partFile,
            isHlsUrl = isHlsUrl
        )
    }

    fun enqueueDownloads(context: Context, requests: List<DownloadRequest>) {
        val appCtx = context.applicationContext
        init(appCtx)
        var addedCount = 0
        synchronized(queueLock) {
            requests.forEach { req ->
                if (_activeTransfers.value.containsKey(req.sourceKey)) return@forEach
                if (findOfflineItem(req.sourceKey) != null) return@forEach
                val spec = createDownloadSpec(
                    appCtx,
                    req.playlistId,
                    req.type,
                    req.sourceKey,
                    req.title,
                    req.subtitle,
                    req.streamUrl,
                    req.extension,
                    req.posterUrl
                )
                downloadSpecs[req.sourceKey] = spec
                downloadQueue.addLast(spec)
                putTransfer(
                    ActiveTransfer(
                        id = spec.transferId,
                        sourceKey = req.sourceKey,
                        type = req.type,
                        title = req.title,
                        subtitle = req.subtitle,
                        bytesWritten = 0L,
                        totalBytes = -1L,
                        elapsedSec = 0L,
                        isRecording = false,
                        isPaused = false,
                        isQueued = true,
                        playlistId = req.playlistId
                    )
                )
                addedCount++
            }
        }
        if (addedCount > 0) {
            showToast(appCtx, "Queued $addedCount episode${if (addedCount == 1) "" else "s"}")
            startNextQueuedIfIdle(appCtx)
        }
    }

    private fun startNextQueuedIfIdle(appCtx: Context): Boolean {
        val nextSpec = synchronized(queueLock) {
            val hasRunningOrPaused = _activeTransfers.value.values.any { !it.isRecording && !it.isQueued }
            if (hasRunningOrPaused) return false
            var candidate: DownloadSpec? = null
            while (downloadQueue.isNotEmpty() && candidate == null) {
                val polled = downloadQueue.removeFirst()
                if (downloadSpecs.containsKey(polled.sourceKey) && _activeTransfers.value[polled.sourceKey]?.isQueued == true) {
                    candidate = polled
                }
            }
            candidate
        } ?: return false
        launchDownloadJob(appCtx, nextSpec)
        return true
    }

    private fun parseTotalBytesFromContentRange(header: String?): Long {
        if (header.isNullOrBlank()) return -1L
        val totalStr = header.substringAfter("/", "").trim()
        return totalStr.toLongOrNull()?.takeIf { it > 0L } ?: -1L
    }

    private fun launchDownloadJob(appCtx: Context, spec: DownloadSpec) {
        val sourceKey = spec.sourceKey
        val stopFlag = AtomicBoolean(false)
        val pauseFlag = AtomicBoolean(false)
        stopFlags[sourceKey] = stopFlag
        pauseFlags[sourceKey] = pauseFlag

        val existingBytes = if (spec.partFile.exists()) spec.partFile.length() else 0L
        putTransfer(
            ActiveTransfer(
                id = spec.transferId,
                sourceKey = sourceKey,
                type = spec.type,
                title = spec.title,
                subtitle = spec.subtitle,
                bytesWritten = existingBytes,
                totalBytes = spec.knownTotalBytes,
                elapsedSec = 0L,
                isRecording = false,
                isPaused = false,
                playlistId = spec.playlistId
            )
        )

        val job = scope.launch {
            var completed = false
            var paused = false
            var outputFileToUse = spec.finalFile
            try {
                if (spec.isHlsUrl) {
                    val (firstFinalUrl, firstText) = fetchUrlTextSync(spec.streamUrl)
                    val mediaUrl = if (firstText.contains("#EXT-X-STREAM-INF")) {
                        resolveHlsMediaPlaylistUrl(firstFinalUrl, firstText)
                    } else {
                        firstFinalUrl
                    }
                    val (resolvedUrl, manifest) = fetchUrlTextSync(mediaUrl)
                    val base = URL(resolvedUrl)
                    val segments = manifest.lines()
                        .map { it.trim() }
                        .filter { it.isNotEmpty() && !it.startsWith("#") }
                        .map { URL(base, it).toString() }

                    val startIdx = spec.hlsCompletedSegments.coerceIn(0, segments.size)
                    val append = startIdx > 0 && spec.partFile.exists()
                    var written = if (append) spec.partFile.length() else 0L

                    FileOutputStream(spec.partFile, append).use { fos ->
                        for (idx in startIdx until segments.size) {
                            if (stopFlag.get() || !isActive) throw CancellationException("Cancelled")
                            if (pauseFlag.get()) {
                                paused = true
                                break
                            }
                            val segConn = openHttpConnection(segments[idx], connectTimeoutMs = 15000, readTimeoutMs = 30000)
                            try {
                                val bytes = segConn.inputStream.use { it.readBytes() }
                                fos.write(bytes)
                                written += bytes.size
                                spec.hlsCompletedSegments = idx + 1
                                val estTotal = if (idx + 1 > 0) (written * segments.size) / (idx + 1) else -1L
                                spec.knownTotalBytes = estTotal
                                updateTransfer(sourceKey) {
                                    it.copy(bytesWritten = written, totalBytes = estTotal, isPaused = pauseFlag.get())
                                }
                            } finally {
                                segConn.disconnect()
                            }
                        }
                        fos.flush()
                    }
                    if (!paused && !stopFlag.get() && isActive) {
                        outputFileToUse = File(spec.targetDir, "${spec.baseName}.ts")
                        completed = true
                    }
                } else {
                    val existing = if (spec.partFile.exists()) spec.partFile.length() else 0L
                    val reqHeaders = if (existing > 0L) mapOf("Range" to "bytes=$existing-") else emptyMap()
                    val conn = openHttpConnection(
                        spec.streamUrl,
                        connectTimeoutMs = 20000,
                        readTimeoutMs = 60000,
                        headers = reqHeaders
                    )
                    try {
                        val code = conn.responseCode
                        val isPartial = code == 206
                        if (code !in 200..299) {
                            throw Exception("HTTP error $code")
                        }
                        val append = isPartial && existing > 0L
                        val contentLen = conn.contentLengthLong
                        val totalBytes = if (isPartial) {
                            parseTotalBytesFromContentRange(conn.getHeaderField("Content-Range"))
                                .takeIf { it > 0L }
                                ?: if (contentLen > 0L) existing + contentLen else spec.knownTotalBytes
                        } else {
                            if (contentLen > 0L) contentLen else -1L
                        }
                        spec.knownTotalBytes = totalBytes
                        var written = if (append) existing else 0L
                        updateTransfer(sourceKey) {
                            it.copy(bytesWritten = written, totalBytes = totalBytes, isPaused = false)
                        }

                        conn.inputStream.use { input ->
                            FileOutputStream(spec.partFile, append).use { fos ->
                                val buffer = ByteArray(32 * 1024)
                                var lastUpdate = System.currentTimeMillis()
                                while (isActive && !stopFlag.get() && !pauseFlag.get()) {
                                    val read = input.read(buffer)
                                    if (read == -1) break
                                    fos.write(buffer, 0, read)
                                    written += read
                                    val now = System.currentTimeMillis()
                                    if (now - lastUpdate >= 250L) {
                                        lastUpdate = now
                                        val writtenSnapshot = written
                                        updateTransfer(sourceKey) {
                                            it.copy(bytesWritten = writtenSnapshot, isPaused = pauseFlag.get())
                                        }
                                    }
                                }
                                fos.flush()
                                val finalSnapshot = written
                                updateTransfer(sourceKey) { it.copy(bytesWritten = finalSnapshot) }
                                if (stopFlag.get() || !isActive) {
                                    throw CancellationException("Cancelled")
                                }
                                if (pauseFlag.get()) {
                                    paused = true
                                } else {
                                    if (written == 0L) throw Exception("Empty download response")
                                    completed = true
                                }
                            }
                        }
                    } finally {
                        conn.disconnect()
                    }
                }
            } catch (e: CancellationException) {
                if (pauseFlag.get()) {
                    paused = true
                } else {
                    if (spec.partFile.exists()) spec.partFile.delete()
                    showToast(appCtx, "Download cancelled: ${spec.title}")
                }
            } catch (e: Exception) {
                if (pauseFlag.get()) {
                    paused = true
                } else {
                    Log.e("IPTV_TRANSFER", "Download error for ${spec.title}", e)
                    if (spec.partFile.exists()) spec.partFile.delete()
                    showToast(appCtx, "Download failed: ${e.message ?: "Error"}")
                }
            } finally {
                stopFlags.remove(sourceKey)
                pauseFlags.remove(sourceKey)
                jobs.remove(sourceKey)

                if (paused && !stopFlag.get()) {
                    val savedBytes = if (spec.partFile.exists()) spec.partFile.length() else 0L
                    updateTransfer(sourceKey) {
                        it.copy(bytesWritten = savedBytes, totalBytes = spec.knownTotalBytes, isPaused = true)
                    }
                    showToast(appCtx, "Download paused: ${spec.title}")
                } else {
                    downloadSpecs.remove(sourceKey)
                    removeTransfer(sourceKey)

                    if (completed && spec.partFile.exists() && spec.partFile.length() > 0L) {
                        if (outputFileToUse.exists()) outputFileToUse.delete()
                        val renamed = spec.partFile.renameTo(outputFileToUse)
                        val savedFile = if (renamed) outputFileToUse else spec.partFile
                        addOfflineItem(
                            appCtx,
                            OfflineMediaItem(
                                id = spec.transferId,
                                type = spec.type,
                                playlistId = spec.playlistId,
                                title = spec.title,
                                subtitle = spec.subtitle,
                                filePath = savedFile.absolutePath,
                                posterUrl = spec.posterUrl,
                                createdAtMs = spec.startMs,
                                durationSec = 0L,
                                sizeBytes = savedFile.length(),
                                sourceKey = sourceKey
                            )
                        )
                        showToast(appCtx, "Downloaded: ${spec.title} (${formatFileSize(savedFile.length())})")
                    }
                    startNextQueuedIfIdle(appCtx)
                }
            }
        }
        jobs[sourceKey] = job
    }

    fun pauseDownload(sourceKey: String) {
        val transfer = _activeTransfers.value[sourceKey] ?: return
        if (transfer.isRecording || transfer.isPaused || transfer.isQueued) return
        pauseFlags[sourceKey]?.set(true)
        updateTransfer(sourceKey) { it.copy(isPaused = true) }
    }

    fun resumeDownload(context: Context, sourceKey: String) {
        val spec = downloadSpecs[sourceKey] ?: return
        if (jobs.containsKey(sourceKey)) return
        val appCtx = context.applicationContext
        // Ensure strictly one active download at a time
        _activeTransfers.value.values
            .filter { !it.isRecording && !it.isPaused && !it.isQueued && it.sourceKey != sourceKey }
            .forEach { pauseDownload(it.sourceKey) }
        updateTransfer(sourceKey) { it.copy(isPaused = false, isQueued = false) }
        showToast(appCtx, "Resuming: ${spec.title}")
        launchDownloadJob(appCtx, spec)
    }

    fun cancelTransfers(sourceKeys: Collection<String>) {
        if (sourceKeys.isEmpty()) return
        val keySet = sourceKeys.toSet()
        synchronized(queueLock) {
            downloadQueue.removeAll { keySet.contains(it.sourceKey) }
        }
        keySet.forEach { key ->
            val transfer = _activeTransfers.value[key]
            if (transfer?.isRecording == true) {
                stopRecording(key)
            } else {
                pauseFlags[key]?.set(false)
                stopFlags[key]?.set(true)
                val activeJob = jobs[key]
                if (activeJob != null) {
                    activeJob.cancel()
                } else {
                    val spec = downloadSpecs.remove(key)
                    spec?.partFile?.let { if (it.exists()) it.delete() }
                    stopFlags.remove(key)
                    pauseFlags.remove(key)
                    removeTransfer(key)
                }
            }
        }
        appContextRef?.let { startNextQueuedIfIdle(it) }
    }

    fun cancelTransfer(sourceKey: String) {
        val transfer = _activeTransfers.value[sourceKey]
        if (transfer?.isRecording == true) {
            stopRecording(sourceKey)
        } else {
            synchronized(queueLock) {
                downloadQueue.removeAll { it.sourceKey == sourceKey }
            }
            pauseFlags[sourceKey]?.set(false)
            stopFlags[sourceKey]?.set(true)
            val activeJob = jobs[sourceKey]
            if (activeJob != null) {
                activeJob.cancel()
            } else {
                // Paused or queued download with no active job
                val spec = downloadSpecs.remove(sourceKey)
                spec?.partFile?.let { if (it.exists()) it.delete() }
                stopFlags.remove(sourceKey)
                pauseFlags.remove(sourceKey)
                removeTransfer(sourceKey)
                appContextRef?.let { startNextQueuedIfIdle(it) }
            }
        }
    }
}
