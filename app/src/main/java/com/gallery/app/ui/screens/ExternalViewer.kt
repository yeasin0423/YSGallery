package com.gallery.app.ui.screens

import android.app.Activity
import android.content.ContentUris
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.exifinterface.media.ExifInterface
import com.gallery.app.data.MediaRepository
import com.gallery.app.model.MediaItem
import com.gallery.app.ui.components.VideoPlayerScreen
import com.gallery.app.ui.design.FullscreenOverlayWindow

/**
 * Photos or videos another app asked to show ("Open with"). Usually one file; the viewer then expands
 * a library file to its whole folder so a single camera shot can be swiped through the camera roll.
 * A camera app can also hand over every shot of its session (as the intent's ClipData); those files are
 * kept after the folder, starting at [uri]. [items] is filled in once the files have been looked at.
 */
class ExternalViewRequest(
    val uri: Uri,
    val uris: List<Uri> = listOf(uri),
    /** Another app asked to edit the file, not just to show it: the editor opens right away. */
    val edit: Boolean = false,
    /**
     * A camera's post-shot hand-over (its review screen, or a plain view launched by the camera):
     * expand the file to the camera folder and show a video as a still with a Play button so the roll
     * can be swiped. Other apps keep the single-file viewer.
     */
    val fromCamera: Boolean = false
) {
    val items = mutableStateOf<List<MediaItem>>(emptyList())
    val initialIndex = mutableStateOf(0)

    /** Takes a deleted file out of the list; the viewer closes by itself once none is left. */
    fun remove(item: MediaItem) {
        items.value = items.value.filter { it.id != item.id }
    }
}

/**
 * Shows the handed-over files in the viewer of the current design; closing returns to the other app.
 * A video from another app opens straight in the full-screen player. A camera hand-over stays in the
 * swiping viewer: photos and videos alike, with a still and a Play button for videos.
 *
 * Files that are in the phone's media library (a camera's shots) get the same viewer as inside the
 * gallery - favourite, edit, share and delete (to the trash, confirmed by the system). Files from
 * elsewhere (a chat app's attachment) cannot be deleted or kept as favourites, so they get the simple
 * share / details bar.
 */
@Composable
fun ExternalMediaViewer(
    request: ExternalViewRequest,
    onClose: () -> Unit,
    favoriteIds: Set<Long> = emptySet(),
    onToggleFavorite: (Long) -> Unit = {},
    /** Receives the saved file after an ACTION_EDIT request, so the caller gets a result. */
    onEditResult: ((Uri) -> Unit)? = null
) {
    val items = request.items.value
    val context = LocalContext.current
    val inLibrary = items.isNotEmpty() && items.all { it.uri.authority == MediaStore.AUTHORITY }

    // The item waiting for the system's "move to trash?" answer.
    var trashing by remember { mutableStateOf<MediaItem?>(null) }
    var deletedAny by remember { mutableStateOf(false) }
    fun removed(item: MediaItem) {
        deletedAny = true
        request.remove(item)
    }
    val trashLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        val item = trashing
        trashing = null
        if (result.resultCode == Activity.RESULT_OK && item != null) removed(item)
    }
    // The last file was deleted: nothing left to show, back to the app that sent them.
    if (deletedAny && items.isEmpty()) {
        androidx.compose.runtime.LaunchedEffect(Unit) { onClose() }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        // A video another app opened with the gallery opens as the player itself, not as the regular
        // media page with a play button. A camera hand-over keeps the pager so the rest of the roll
        // can be swiped; its videos show a Play button instead of starting by themselves.
        val openedItem = items.getOrNull(
            request.initialIndex.value.coerceIn(0, items.lastIndex.coerceAtLeast(0))
        )
        val openedVideo = openedItem?.takeIf { it.isVideo && !request.fromCamera }
        if (openedVideo != null) {
            // The player lives in the full-display host so it reaches the camera cutout in landscape
            // instead of leaving a strip at the side of the window.
            FullscreenOverlayWindow {
                VideoPlayerScreen(
                    item = openedVideo,
                    onClose = onClose,
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else if (items.isNotEmpty()) {
            MediaDetailScreen(
                mediaList = items,
                initialIndex = request.initialIndex.value.coerceIn(0, items.lastIndex),
                onBack = onClose,
                onTrashItem = { item ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        val pending = runCatching {
                            MediaStore.createTrashRequest(context.contentResolver, listOf(item.uri), true)
                        }.getOrNull()
                        if (pending != null) {
                            trashing = item
                            trashLauncher.launch(IntentSenderRequest.Builder(pending.intentSender).build())
                        }
                    } else if (runCatching { context.contentResolver.delete(item.uri, null, null) > 0 }.getOrDefault(false)) {
                        removed(item)
                    }
                },
                onRenameItem = { _, _ -> },
                isFavorite = { it in favoriteIds },
                onToggleFavorite = onToggleFavorite,
                viewOnly = !inLibrary,
                allowRename = false,
                startInEditor = request.edit,
                // Only an ACTION_EDIT caller waits for a result; a plain "Open with" must not be
                // closed just because the user edited the file from the gallery.
                onEditResult = if (request.edit) onEditResult else null
            )
        }
    }
}

/**
 * Loads every file of [request] (blocking I/O; call it off the main thread). Files that no longer
 * exist - a shot deleted since the camera handed the list over - are left out rather than shown blank.
 *
 * A file from the phone's media library is expanded to its whole folder only for a camera hand-over:
 * tapping one camera shot then swipes through every photo and video in the camera roll, even when the
 * camera handed over only the file that was tapped. A file opened by any other app stays on that item
 * (plus whatever ClipData the sender attached).
 */
suspend fun loadExternalRequest(context: Context, request: ExternalViewRequest, typeHint: String?) {
    val readable = request.uris.filter { uri ->
        uri == request.uri || runCatching {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { true } ?: false
        }.getOrDefault(false)
    }
    val handled = readable.map { uri -> externalMediaItem(context, uri, typeHint.takeIf { uri == request.uri }) }
    val opened = handled.firstOrNull { it.uri == request.uri }

    // The opened file's folder, when it is a real MediaStore row. getAllMedia(bucketId) never applies
    // the hidden-album filter, so a deliberately hidden camera folder still swipes normally here.
    val siblings = if (request.fromCamera && opened != null && opened.bucketId.isNotBlank() &&
        opened.uri.authority == MediaStore.AUTHORITY
    ) {
        runCatching {
            MediaRepository(context).getAllMedia(bucketId = opened.bucketId, includeHidden = true)
        }.getOrDefault(emptyList())
    } else {
        emptyList()
    }

    val items = if (siblings.isEmpty()) {
        handled
    } else {
        // Keep any extra files the sender attached from another folder, after the opened file's folder.
        val seen = siblings.mapTo(HashSet<Any>()) { it.externalKey }
        siblings + handled.filter { it.externalKey !in seen }
    }
    val openedKey = opened?.externalKey
    request.initialIndex.value = items.indexOfFirst { it.externalKey == openedKey }.coerceAtLeast(0)
    request.items.value = items
}

/**
 * Identifies a media file across MediaStore collections: a sender may hand over
 * `external/file/123`, while the folder query returns `external/images/media/123` for the same row.
 */
private val MediaItem.externalKey: Any
    get() = if (uri.authority == MediaStore.AUTHORITY) id else uri

/**
 * Builds a [MediaItem] for a URI handed over by another app. It may come from MediaStore, a file manager's
 * FileProvider or a chat app, so every detail is optional: whatever can't be read stays at its default.
 * Runs blocking I/O; call it off the main thread.
 */
fun externalMediaItem(context: Context, uri: Uri, typeHint: String?): MediaItem {
    val resolver = context.contentResolver
    val mime = runCatching { resolver.getType(uri) }.getOrNull()?.takeIf { '/' in it && !it.endsWith("/*") }
        ?: typeHint?.takeIf { '/' in it }
        ?: ""
    val isVideo = mime.startsWith("video/")

    var name = uri.lastPathSegment?.substringAfterLast('/').orEmpty()
    var width = 0
    var height = 0
    var orientation = 0
    var durationMs = 0L
    var dateModified = 0L
    var dateTaken = 0L
    var dataPath = ""
    var relativePath = ""
    var bucketId = ""
    var bucketName = ""

    runCatching {
        resolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                fun long(column: String): Long? =
                    cursor.getColumnIndex(column).takeIf { it >= 0 && !cursor.isNull(it) }?.let { cursor.getLong(it) }
                cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME).takeIf { it >= 0 }
                    ?.let { cursor.getString(it) }?.takeIf { it.isNotBlank() }?.let { name = it }
                width = long(MediaStore.MediaColumns.WIDTH)?.toInt() ?: 0
                height = long(MediaStore.MediaColumns.HEIGHT)?.toInt() ?: 0
                orientation = long(MediaStore.MediaColumns.ORIENTATION)?.toInt() ?: 0
                durationMs = long(MediaStore.MediaColumns.DURATION) ?: 0L
                dateModified = long(MediaStore.MediaColumns.DATE_MODIFIED) ?: 0L
                dateTaken = (long(MediaStore.MediaColumns.DATE_TAKEN) ?: 0L) / 1000L
                // Where it lives (library files only): the details show the folder.
                fun text(column: String): String? =
                    cursor.getColumnIndex(column).takeIf { it >= 0 && !cursor.isNull(it) }?.let { cursor.getString(it) }
                text(MediaStore.MediaColumns.DATA)?.let { dataPath = it }
                text(MediaStore.MediaColumns.RELATIVE_PATH)?.let { relativePath = it }
                text(MediaStore.MediaColumns.BUCKET_ID)?.let { bucketId = it }
                text(MediaStore.MediaColumns.BUCKET_DISPLAY_NAME)?.let { bucketName = it }
            }
        }
    }

    // Outside MediaStore the size and rotation have to come from the file itself; the zoom needs the size.
    if (!isVideo && (width <= 0 || height <= 0)) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            width = bounds.outWidth.coerceAtLeast(0)
            height = bounds.outHeight.coerceAtLeast(0)
        }
        runCatching {
            resolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                orientation = exif.rotationDegrees
                if (dateTaken <= 0L) {
                    exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)?.let { raw ->
                        runCatching { java.text.SimpleDateFormat("yyyy:MM:dd HH:mm:ss", java.util.Locale.US).parse(raw) }
                            .getOrNull()?.let { dateTaken = it.time / 1000L }
                    }
                }
            }
        }
    }

    return MediaItem(
        // A library file keeps its MediaStore id (so favourites match the gallery's); anything else gets
        // a negative one, which can never collide with a MediaStore id.
        id = if (uri.authority == MediaStore.AUTHORITY) {
            runCatching { ContentUris.parseId(uri) }.getOrNull()?.takeIf { it >= 0 }
        } else {
            null
        } ?: (-1L - (uri.toString().hashCode().toLong() and 0xFFFFFFFFL)),
        uri = uri,
        isVideo = isVideo,
        dateAdded = dateModified,
        durationMs = durationMs,
        displayName = name,
        dateModified = dateModified,
        mimeType = mime,
        dateTaken = dateTaken,
        width = width,
        height = height,
        orientation = orientation,
        dataPath = dataPath,
        relativePath = relativePath,
        bucketId = bucketId,
        bucketDisplayName = bucketName
    )
}
