package com.gallery.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Log
import android.util.Size
import com.gallery.app.PerformanceProfile
import com.gallery.app.model.MediaItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

/**
 * Permanent internal thumbnail cache service.
 * Eliminates MicroSD I/O bus latency by caching downsampled thumbnails (250x250 px, WebP, 75% quality)
 * permanently on internal high-speed UFS storage (context.cacheDir.resolve("thumbnails")).
 *
 * Cache naming format: "${mediaItem.id}_${mediaItem.dateModified}.webp"
 * Includes a quiet background pre-indexer that step-by-step pre-caches missing thumbnails.
 */
class ThumbnailManager private constructor(private val context: Context) {

    val cacheDir: File = context.cacheDir.resolve("thumbnails").apply {
        if (!exists()) {
            mkdirs()
        }
    }

    private val preindexScope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(2))
    private var preindexJob: Job? = null

    /**
     * Current manual graphics quality tier. Drives thumbnail pixel size and JPEG quality for
     * newly-written cache entries; applies instantly since it only affects future writes.
     */
    @Volatile
    var quality: PerformanceProfile = PerformanceProfile.MEDIUM

    val thumbnailPx: Int
        get() = when (quality) {
            PerformanceProfile.LOW -> 120
            PerformanceProfile.MEDIUM -> 160
            // HIGH/ULTRA target stronger devices, which can afford visibly sharper grid tiles -
            // especially once pinch-zoom shows fewer, larger columns (bigger tiles = more upscaling).
            PerformanceProfile.HIGH -> 220
            PerformanceProfile.ULTRA -> 320
        }

    /**
     * Video frames get a larger cache entry than photos. A grid tile is roughly 250-540 px wide
     * depending on the column count, and a video frame decoded at [thumbnailPx] (160 px at MEDIUM)
     * then upscaled to fill it looked visibly soft next to the full-screen player. Decoding the
     * first frame at a size that already covers the tile keeps the grid crisp without touching the
     * photo cache budget.
     */
    val videoThumbnailPx: Int
        get() = when (quality) {
            PerformanceProfile.LOW -> 240
            PerformanceProfile.MEDIUM -> 320
            PerformanceProfile.HIGH -> 480
            PerformanceProfile.ULTRA -> 640
        }

    /** Thumbnail target resolution for an item, which is larger for videos. */
    fun thumbnailPxFor(isVideo: Boolean): Int = if (isVideo) videoThumbnailPx else thumbnailPx

    private val jpegQuality: Int
        get() = when (quality) {
            PerformanceProfile.LOW -> 60
            PerformanceProfile.MEDIUM -> 70
            PerformanceProfile.HIGH -> 80
            PerformanceProfile.ULTRA -> 85
        }

    @Volatile
    private var isPreindexingPaused: Boolean = false

    /**
     * Items whose thumbnail could not be decoded (broken or unsupported files). Remembered for the
     * process lifetime so neither scrolling nor the pre-indexer keeps retrying an expensive
     * MediaMetadataRetriever / decoder setup for them every time they come into view.
     */
    private val failedThumbnails = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    private fun failureKey(id: Long, dateModified: Long) = "${id}_$dateModified"

    fun hasThumbnailFailed(id: Long, dateModified: Long): Boolean = failureKey(id, dateModified) in failedThumbnails

    fun markThumbnailFailed(id: Long, dateModified: Long) {
        failedThumbnails.add(failureKey(id, dateModified))
    }

    /**
     * Resolves the internal cache file location for a given [MediaItem].
     */
    fun getThumbnailFile(item: MediaItem): File {
        return getThumbnailFile(item.id, item.dateModified, thumbnailPxFor(item.isVideo))
    }

    /**
     * Resolves the internal cache file location for a given [id] and [dateModified].
     * The current pixel size is baked into the filename so raising the graphics quality
     * (and therefore the target resolution) naturally misses the old, lower-res cache
     * entry instead of silently reusing it - [cleanupOutdatedThumbnails] then sweeps the
     * stale file away once the new one is written.
     */
    fun getThumbnailFile(id: Long, dateModified: Long): File {
        return getThumbnailFile(id, dateModified, thumbnailPx)
    }

    fun getThumbnailFile(id: Long, dateModified: Long, px: Int): File {
        val jpg = cacheDir.resolve("${id}_${dateModified}_${px}.jpg")
        if (jpg.exists()) return jpg
        val webp = cacheDir.resolve("${id}_${dateModified}_${px}.webp")
        if (webp.exists()) return webp
        return jpg
    }

    /**
     * Returns true if a non-empty cache file already exists on internal storage.
     */
    fun isCached(item: MediaItem): Boolean {
        return isCached(item.id, item.dateModified, thumbnailPxFor(item.isVideo))
    }

    /**
     * Returns true if a non-empty cache file already exists on internal storage for [id] and [dateModified].
     */
    fun isCached(id: Long, dateModified: Long): Boolean {
        return isCached(id, dateModified, thumbnailPx)
    }

    fun isCached(id: Long, dateModified: Long, px: Int): Boolean {
        val file = getThumbnailFile(id, dateModified, px)
        return file.exists() && file.length() > 0L
    }

    /**
     * Retrieves an existing cached thumbnail File, or decodes a new one and saves it to internal
     * storage.
     */
    suspend fun getOrCreateThumbnailFile(item: MediaItem): File? = withContext(Dispatchers.IO) {
        getOrCreateThumbnailFile(item.uri, item.isVideo, item.id, item.dateModified)
    }

    /**
     * Retrieves an existing cached thumbnail File, or decodes a new one and saves it to internal
     * storage.
     */
    suspend fun getOrCreateThumbnailFile(
        uri: Uri,
        isVideo: Boolean,
        id: Long,
        dateModified: Long
    ): File? = withContext(Dispatchers.IO) {
        val px = thumbnailPxFor(isVideo)
        val targetFile = getThumbnailFile(id, dateModified, px)
        if (targetFile.exists() && targetFile.length() > 0L) {
            return@withContext targetFile
        }
        if (hasThumbnailFailed(id, dateModified)) return@withContext null

        val bitmap = loadThumbnailBitmap(uri, isVideo, px, px)
        if (bitmap == null) {
            markThumbnailFailed(id, dateModified)
            return@withContext null
        }
        if (saveBitmapToCache(bitmap, targetFile)) {
            cleanupOutdatedThumbnails(id, targetFile.name)
            targetFile
        } else {
            null
        }
    }

    /**
     * Decodes a downsampled thumbnail bitmap.
     *
     * Videos are decoded from their own first frame instead of [android.content.ContentResolver.loadThumbnail],
     * because MediaStore may return a different representative frame: the grid then showed one moment
     * of the clip while the full-screen viewer showed another. The viewer uses Coil's video decoder,
     * which also takes the first frame, so both now agree. If that decode fails we still fall back to
     * the system thumbnail.
     */
    fun loadThumbnailBitmap(
        uri: Uri,
        isVideo: Boolean,
        targetWidth: Int = thumbnailPx,
        targetHeight: Int = thumbnailPx
    ): Bitmap? {
        if (isVideo) {
            loadVideoFrame(uri, targetWidth, targetHeight)?.let { return it }
        }

        try {
            return context.contentResolver.loadThumbnail(uri, Size(targetWidth, targetHeight), null)
        } catch (_: Throwable) {
            // Fallback below
        }

        return if (isVideo) {
            // The frame decode above is the preferred path for videos; the system thumbnail is
            // only a last resort, and if it also failed there is nothing left to try.
            null
        } else {
            loadImageThumbnailFallback(uri, targetWidth, targetHeight)
        }
    }

    private fun loadImageThumbnailFallback(
        uri: Uri,
        reqWidth: Int,
        reqHeight: Int
    ): Bitmap? {
        return try {
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            }

            options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight)
            options.inJustDecodeBounds = false
            options.inPreferredConfig = Bitmap.Config.RGB_565

            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            }
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Decodes the video's first frame directly at (at most) [reqWidth] x [reqHeight], preserving
     * the frame's aspect ratio. The viewer's Coil video decoder also takes the first frame, so the
     * grid tile and the full-screen page now show the same moment of the clip.
     */
    private fun loadVideoFrame(uri: Uri, reqWidth: Int, reqHeight: Int): Bitmap? {
        return try {
            val retriever = MediaMetadataRetriever()
            val frame = try {
                retriever.setDataSource(context, uri)
                val rotation = retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION
                )?.toIntOrNull() ?: 0
                val rawWidth = retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH
                )?.toIntOrNull() ?: 0
                val rawHeight = retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT
                )?.toIntOrNull() ?: 0
                val srcWidth = if (rotation == 90 || rotation == 270) rawHeight else rawWidth
                val srcHeight = if (rotation == 90 || rotation == 270) rawWidth else rawHeight

                val scaled = if (srcWidth > 0 && srcHeight > 0 && reqWidth > 0 && reqHeight > 0) {
                    val scale = minOf(
                        reqWidth.toFloat() / srcWidth,
                        reqHeight.toFloat() / srcHeight
                    ).coerceAtMost(1f)
                    val dstWidth = (srcWidth * scale).roundToInt().coerceAtLeast(1)
                    val dstHeight = (srcHeight * scale).roundToInt().coerceAtLeast(1)
                    retriever.getScaledFrameAtTime(
                        0L,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                        dstWidth,
                        dstHeight
                    )
                } else {
                    null
                }
                // getScaledFrameAtTime can reject some codecs even when a plain frame decode works.
                scaled ?: retriever.frameAtTime
            } finally {
                retriever.release()
            }
            when {
                frame == null -> null
                frame.config == Bitmap.Config.RGB_565 -> frame
                else -> frame.copy(Bitmap.Config.RGB_565, false) ?: frame
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
        val (height: Int, width: Int) = options.outHeight to options.outWidth
        var inSampleSize = 1

        if (height > reqHeight || width > reqWidth) {
            val halfHeight: Int = height / 2
            val halfWidth: Int = width / 2

            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    /**
     * Compresses bitmap to JPEG format at 75% quality using fast SIMD libjpeg-turbo.
     */
    fun saveBitmapToCache(bitmap: Bitmap, targetFile: File): Boolean {
        return try {
            val tempFile = File.createTempFile("thumb_tmp_", ".tmp", cacheDir)
            val compressBitmap = if (bitmap.config == Bitmap.Config.HARDWARE) {
                bitmap.copy(Bitmap.Config.ARGB_8888, false) ?: bitmap
            } else {
                bitmap
            }

            FileOutputStream(tempFile).use { out ->
                compressBitmap.compress(Bitmap.CompressFormat.JPEG, jpegQuality, out)
                out.flush()
            }

            if (tempFile.length() > 0L) {
                if (targetFile.exists()) {
                    targetFile.delete()
                }
                tempFile.renameTo(targetFile)
            } else {
                tempFile.delete()
                false
            }
        } catch (e: Exception) {
            Log.w("ThumbnailManager", "Failed to write cached thumbnail ${targetFile.name}", e)
            false
        }
    }

    /**
     * Asynchronously writes a decoded bitmap to internal UFS cache without blocking the caller.
     * Subsequent accesses will load the cached file directly at hardware speed.
     */
    fun saveBitmapAsync(bitmap: Bitmap, targetFile: File, id: Long) {
        if (targetFile.exists() && targetFile.length() > 0L) return
        preindexScope.launch {
            if (!targetFile.exists() || targetFile.length() == 0L) {
                if (saveBitmapToCache(bitmap, targetFile)) {
                    cleanupOutdatedThumbnails(id, targetFile.name)
                }
            }
        }
    }

    /**
     * Deletes older thumbnails for the same item ID when the media item was updated/modified.
     */
    private fun cleanupOutdatedThumbnails(id: Long, currentFileName: String) {
        try {
            val prefix = "${id}_"
            cacheDir.listFiles { _, name ->
                name.startsWith(prefix) && (name.endsWith(".jpg") || name.endsWith(".webp")) && name != currentFileName
            }?.forEach { it.delete() }
        } catch (_: Exception) {}
    }

    /**
     * Quietly walks [items] in the background and pre-decodes any thumbnail that isn't cached
     * yet, so scrolling into previously-unseen content hits the disk cache instead of paying a
     * full decode on the frame it first becomes visible. Disabled entirely on LOW (weakest
     * devices skip the extra background work), throttled more gently as quality increases.
     * A short delay between items - rather than firing everything at once - is what keeps this
     * from overheating/draining battery on older SoCs while still catching up over time.
     */
    fun startPreindexing(items: List<MediaItem>) {
        if (quality == PerformanceProfile.LOW) return
        val batchDelayMs = when (quality) {
            PerformanceProfile.LOW -> return
            PerformanceProfile.MEDIUM -> 30L
            PerformanceProfile.HIGH -> 12L
            PerformanceProfile.ULTRA -> 4L
        }

        preindexJob?.cancel()
        isPreindexingPaused = false
        preindexJob = preindexScope.launch {
            // One directory listing instead of two stat calls per item: with thousands of items that are
            // almost all cached already, the old walk spent tens of seconds just delaying between hits.
            val cachedNames = cacheDir.list()?.toHashSet() ?: hashSetOf()
            for (item in items) {
                if (!isActive) return@launch
                while (isPreindexingPaused) {
                    if (!isActive) return@launch
                    delay(200)
                }
                val px = thumbnailPxFor(item.isVideo)
                val base = "${item.id}_${item.dateModified}_$px"
                if ("$base.jpg" in cachedNames || "$base.webp" in cachedNames) continue
                getOrCreateThumbnailFile(item)
                delay(batchDelayMs)
            }
            completedItems = items
        }
    }

    /** The list the last pre-indexing pass fully completed for, so an idle grid doesn't restart it. */
    @Volatile
    private var completedItems: List<MediaItem>? = null

    /** Pauses the background pre-indexer without losing its place - e.g. while the user is actively flinging the grid. */
    fun pausePreindexing() {
        isPreindexingPaused = true
    }

    /** Resumes a paused pre-indexer, or starts a fresh one if none is running. */
    fun resumePreindexing(items: List<MediaItem>) {
        isPreindexingPaused = false
        if (preindexJob?.isActive != true && completedItems !== items) {
            startPreindexing(items)
        }
    }

    fun stopPreindexing() {
        preindexJob?.cancel()
        preindexJob = null
        isPreindexingPaused = false
    }

    companion object {
        @Volatile
        private var instance: ThumbnailManager? = null

        fun getInstance(context: Context): ThumbnailManager {
            return instance ?: synchronized(this) {
                instance ?: ThumbnailManager(context.applicationContext).also { instance = it }
            }
        }
    }
}
