package com.gallery.app
import com.gallery.app.ui.i18n.strings

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gallery.app.ui.components.BottomNavigationBar
import com.gallery.app.ui.components.LocalVideoSeekSeconds
import com.gallery.app.ui.components.MoveToAlbumBottomSheet
import com.gallery.app.ui.components.SelectionActionBar
import com.gallery.app.ui.design.LocalContentHaze
import com.gallery.app.ui.design.LocalGraphicsQuality
import com.gallery.app.ui.design.LocalOverlayHost
import com.gallery.app.ui.design.LocalRootHaze
import com.gallery.app.ui.design.OverlayHost
import com.gallery.app.ui.design.OverlayHostState
import com.gallery.app.ui.design.LocalFullscreenOverlayHost
import com.gallery.app.ui.design.OverlayWindow
import com.gallery.app.ui.design.ThemedDialog
import com.gallery.app.ui.design.DialogButton
import com.gallery.app.ui.design.DialogButtonStyle
import com.gallery.app.ui.design.ThemedProgressBar
import com.gallery.app.ui.design.screenBackground
import com.gallery.app.ui.qualityTween
import com.gallery.app.ui.screens.AlbumsScreen
import com.gallery.app.ui.screens.CreateAlbumDialog
import com.gallery.app.ui.screens.FavoritesScreen
import com.gallery.app.ui.screens.GalleryScreen
import com.gallery.app.ui.screens.MediaDetailScreen
import com.gallery.app.ui.screens.MenuScreen
import com.gallery.app.ui.screens.PermissionScreen
import com.gallery.app.ui.screens.TrashScreen
import com.gallery.app.ui.theme.GalleryTheme
import com.gallery.app.ui.theme.LocalAppTheme
import com.gallery.app.ui.theme.ThemeState
import com.gallery.app.ui.viewmodel.DetailSource
import com.gallery.app.ui.viewmodel.GalleryTab
import com.gallery.app.ui.viewmodel.GalleryUiState
import com.gallery.app.ui.viewmodel.GalleryViewModel
import com.gallery.app.ui.viewmodel.MediaFilter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import com.gallery.app.ui.design.AppMotionDurationScale
import com.gallery.app.ui.design.LocalMediaOpenOrigin
import com.gallery.app.ui.design.MediaOpenOrigin
import com.gallery.app.ui.design.MediaZoomTransition
import com.gallery.app.ui.design.SwitchTransitionState
import com.gallery.app.ui.design.blockTouchesBelow
import com.gallery.app.ui.design.pushSpec
import com.gallery.app.ui.design.pushTransition
import com.gallery.app.ui.design.tabSwitchSpec
import com.gallery.app.ui.design.tabSwitchTransition
import kotlin.math.sign
import dev.chrisbanes.haze.HazeState
import com.gallery.app.ui.design.HazeSource
import com.gallery.app.ui.design.BottomEdgeFade
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import com.gallery.app.model.MediaItem
import com.gallery.app.ui.collage.CollageEditorScreen
import com.gallery.app.ui.editor.LocalOnMediaEdited
import com.gallery.app.ui.screens.ExternalMediaViewer
import com.gallery.app.ui.screens.ExternalViewRequest
import com.gallery.app.ui.screens.loadExternalRequest
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Screens pushed over the main tabs. */
private enum class PushedScreen { FAVORITES, TRASH, SETTINGS }

/** What a PICK / GET_CONTENT caller asked for: which kinds of media, and whether it takes several. */
data class PickRequest(val images: Boolean, val videos: Boolean, val multiple: Boolean = false)

class MainActivity : ComponentActivity() {

    private val viewModel: GalleryViewModel by viewModels()

    /** Set when another app opened a photo or video with "Open with"; the viewer then swipes its folder. */
    private val viewRequest = mutableStateOf<ExternalViewRequest?>(null)

    /**
     * Set when another app asked for a photo or video (a profile picture, the wallpaper, the Quick
     * Settings header image). Tapping a grid item opens the picker preview, whose tick hands the
     * choice back; a caller that allows several gets tickable tiles instead.
     */
    private val pickRequest = mutableStateOf<PickRequest?>(null)

    @OptIn(ExperimentalComposeUiApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Automatic brightness: a recreated activity has a new uiMode, so settle the palette before
        // the first frame instead of flashing the previous one.
        ThemeState.syncWithSystem(this)
        handleIntent(intent)

        // Compose would otherwise scale every animation by the system "animator duration scale"
        // developer option, and at 0x skip them all. The app's own graphics quality decides instead.
        val recomposer = window.decorView.createLifecycleAwareWindowRecomposer(AppMotionDurationScale, lifecycle)
        setContent(parent = recomposer) {
            GalleryTheme {
                // Closing a handed-over file returns to the app that sent it, like the system gallery does.
                GalleryApp(
                    viewModel = viewModel,
                    viewRequest = viewRequest.value,
                    onCloseViewRequest = { finish() },
                    onExternalEditResult = { uri ->
                        // The caller asked to edit this file: hand the saved result back and leave.
                        val result = Intent()
                        result.setData(uri)
                        result.setClipData(ClipData.newRawUri(null, uri))
                        result.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        setResult(RESULT_OK, result)
                        finish()
                    },
                    pickRequest = pickRequest.value,
                    onPick = { returnPicked(listOf(it)) },
                    onCancelPick = { cancelPick() },
                    onConfirmPick = { returnPicked(it) }
                )
            }
        }
    }

    /**
     * Keeps the single One UI launcher entry enabled, but only once the gallery is out of sight: Android
     * closes a task whose launcher entry gets disabled, so switching it while the app is open would shut
     * the app in front of the user. (A rotation also stops the activity; that is left alone.)
     */
    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            com.gallery.app.util.LauncherIcon.apply(applicationContext)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        when (intent?.action) {
            Intent.ACTION_VIEW -> {
                pickRequest.value = null
                // Only a camera's hand-over swipes through the folder; a file manager or chat app
                // opening the same file stays on that one item.
                handleViewIntent(intent, fromCamera = isCameraCaller())
            }
            // The system screenshot preview's "Edit" button, or any other app that hands a photo
            // over for editing: show it in the viewer with the editor already open.
            Intent.ACTION_EDIT -> {
                pickRequest.value = null
                handleViewIntent(intent, edit = true)
            }
            // The OEM camera's post-shot review screen. This is the shot gallery: expand it to the
            // camera folder and show videos as a still with a Play button so they can be swiped.
            "com.android.camera.action.REVIEW", "android.provider.action.REVIEW" -> {
                pickRequest.value = null
                handleViewIntent(intent, fromCamera = true)
            }
            // "Attach to" / set as wallpaper behaves like "Open with", not like the camera review.
            Intent.ACTION_ATTACH_DATA -> {
                pickRequest.value = null
                handleViewIntent(intent)
            }
            Intent.ACTION_PICK, Intent.ACTION_GET_CONTENT -> handlePickIntent(intent)
        }
    }

    /**
     * True when another app's plain ACTION_VIEW came from a camera. Cameras that do not use the
     * REVIEW actions often launch a normal view from their post-shot screen, so compare the caller
     * (referrer or calling package) with the apps that answer ACTION_IMAGE_CAPTURE.
     */
    private fun isCameraCaller(): Boolean {
        // getReferrer() returns the caller's package as an android-app:// URI when it is known; it
        // understands both EXTRA_REFERRER and the referrer Android records for the launch.
        val caller = callingPackage
            ?: referrer?.takeIf { it.scheme == "android-app" }?.host
            ?: return false
        val cameraPackages = runCatching {
            packageManager.queryIntentActivities(
                Intent(MediaStore.ACTION_IMAGE_CAPTURE),
                PackageManager.MATCH_DEFAULT_ONLY
            ).mapNotNull { it.activityInfo?.packageName }.toSet()
        }.getOrDefault(emptySet())
        return caller in cameraPackages || caller.contains("camera", ignoreCase = true)
    }

    private fun handlePickIntent(intent: Intent) {
        viewRequest.value = null
        // A pick always starts from a clean gallery, even when the intent arrives while the app is
        // open in the middle of a selection or with a photo in the viewer.
        viewModel.clearSelection()
        viewModel.closeDetail()
        viewModel.selectTab(GalleryTab.BILDER)
        val type = intent.type.orEmpty()
        // Some callers send no type and only a MediaStore collection uri; the path names the kind.
        val data = intent.dataString.orEmpty()
        val unknown = type.isEmpty() || type == "*/*"
        val images = if (unknown) {
            data.contains("/images") || !data.contains("/video")
        } else {
            type.contains("image")
        }
        val videos = if (unknown) {
            data.contains("/video") || !data.contains("/images")
        } else {
            type.contains("video")
        }
        val multiple = intent.getBooleanExtra(Intent.EXTRA_ALLOW_MULTIPLE, false)
        // A caller that names neither kind gets the normal gallery and may pick anything.
        pickRequest.value = if (images || videos) {
            PickRequest(images, videos, multiple)
        } else {
            PickRequest(true, true, multiple)
        }
        // Show only what the caller can take. The activity finishes after picking, so this filter is
        // not left behind for the next normal launch.
        viewModel.selectFilter(
            when {
                images && !videos -> MediaFilter.IMAGES
                videos && !images -> MediaFilter.VIDEOS
                else -> MediaFilter.ALL
            }
        )
    }

    /** The picker was closed without a choice: back to the app that asked, with no result. */
    private fun cancelPick() {
        pickRequest.value = null
        finish()
    }

    /** Hands the picked item (or every ticked item) back to the app that asked and closes the gallery. */
    private fun returnPicked(items: List<MediaItem>) {
        val request = pickRequest.value ?: return
        if (items.isEmpty()) return
        for (item in items) {
            if (item.isVideo && !request.videos) {
                Toast.makeText(this, strings.choosePhotoHint, Toast.LENGTH_SHORT).show()
                return
            }
            if (!item.isVideo && !request.images) {
                Toast.makeText(this, strings.chooseVideoHint, Toast.LENGTH_SHORT).show()
                return
            }
        }
        setResult(
            RESULT_OK,
            Intent().apply {
                // `data` stays the first item so callers that ignore ClipData still get something.
                data = items.first().uri
                if (request.multiple) {
                    clipData = ClipData.newRawUri("", items.first().uri).apply {
                        items.drop(1).forEach { addItem(ClipData.Item(it.uri)) }
                    }
                }
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        )
        finish()
    }

    private fun handleViewIntent(intent: Intent?, edit: Boolean = false, fromCamera: Boolean = false) {
        val action = intent?.action
        if (action != Intent.ACTION_VIEW && action != Intent.ACTION_EDIT &&
            action != Intent.ACTION_ATTACH_DATA &&
            action != "com.android.camera.action.REVIEW" &&
            action != "android.provider.action.REVIEW"
        ) {
            return
        }
        val uri = intent.data ?: return
        // A camera may attach every shot of its session as ClipData, so they can be swiped through. The
        // opened file is always part of the list, even if the sender left it out.
        val clip = intent.clipData
        val attached = if (clip != null) (0 until clip.itemCount).mapNotNull { clip.getItemAt(it).uri } else emptyList()
        val uris = (if (uri in attached) attached else listOf(uri) + attached).distinct()
        val request = ExternalViewRequest(uri, uris, edit = edit, fromCamera = fromCamera)
        viewRequest.value = request
        val typeHint = intent.type
        lifecycleScope.launch {
            withContext(Dispatchers.IO) { loadExternalRequest(applicationContext, request, typeHint) }
        }
    }
}

@Composable
fun GalleryApp(
    viewModel: GalleryViewModel,
    viewRequest: ExternalViewRequest? = null,
    onCloseViewRequest: () -> Unit = {},
    onExternalEditResult: (Uri) -> Unit = {},
    pickRequest: PickRequest? = null,
    onPick: (MediaItem) -> Unit = {},
    onCancelPick: () -> Unit = {},
    onConfirmPick: (List<MediaItem>) -> Unit = {}
) {
    val graphicsQuality by viewModel.graphicsQuality.collectAsStateWithLifecycle()
    val videoSeekSeconds by viewModel.videoSeekSeconds.collectAsStateWithLifecycle()

    // Two blur backdrops: the whole window (behind dialogs, sheets and menus) and the tab content
    // (behind the floating bottom bar). Overlays render in-window through the OverlayHost so they can
    // blur real app content on every API 31+ device.
    val rootHaze = remember { HazeState() }
    val contentHaze = remember { HazeState() }
    val overlayHost = remember { OverlayHostState() }
    // Full-display pages (video player, editors) live in their own un-inset host.
    val fullscreenOverlayHost = remember { OverlayHostState() }
    val mediaOpenOrigin = remember { MediaOpenOrigin() }
    // An edited copy was saved: reload so it shows up in the grid and its album.
    val onMediaEdited: () -> Unit = remember(viewModel) { { viewModel.refreshAfterEdit() } }
    CompositionLocalProvider(
        LocalMediaOpenOrigin provides mediaOpenOrigin,
        LocalGraphicsQuality provides graphicsQuality,
        LocalVideoSeekSeconds provides videoSeekSeconds,
        LocalRootHaze provides rootHaze,
        LocalContentHaze provides contentHaze,
        LocalOverlayHost provides overlayHost,
        LocalFullscreenOverlayHost provides fullscreenOverlayHost,
        LocalOnMediaEdited provides onMediaEdited
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // In landscape the navigation bar and camera cutout sit at the sides; content keeps clear of them so
            // no button ends up underneath. The background still reaches the screen edges.
            val sideInsets = androidx.compose.foundation.layout.WindowInsets.safeDrawing
                .only(androidx.compose.foundation.layout.WindowInsetsSides.Horizontal)
            HazeSource(rootHaze, Modifier.fillMaxSize().screenBackground()) {
                Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(sideInsets)) {
                    if (viewRequest != null) {
                        val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
                        ExternalMediaViewer(
                            viewRequest,
                            onClose = onCloseViewRequest,
                            favoriteIds = favoriteIds,
                            onToggleFavorite = { viewModel.toggleFavorite(it) },
                            onEditResult = onExternalEditResult
                        )
                    } else {
                        GalleryAppContent(viewModel, contentHaze, pickRequest, onPick, onCancelPick, onConfirmPick)
                    }
                }
            }
            Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(sideInsets)) {
                OverlayHost(overlayHost)
            }
            // The video player covers the whole display, cutout and system bars included.
            OverlayHost(fullscreenOverlayHost)
        }
    }
}

@Composable
private fun GalleryAppContent(
    viewModel: GalleryViewModel,
    contentHaze: HazeState,
    pickRequest: PickRequest? = null,
    onPick: (MediaItem) -> Unit = {},
    onCancelPick: () -> Unit = {},
    onConfirmPick: (List<MediaItem>) -> Unit = {}
) {
    val context = LocalContext.current
    val onMediaEdited = LocalOnMediaEdited.current
    val lifecycleOwner = LocalLifecycleOwner.current
    // "1.1", plus what kind of build it is: a debug build, or a release build of a version still in testing.
    val appVersionName = remember(strings) {
        val version = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull() ?: ""
        when {
            version.isBlank() -> ""
            BuildConfig.DEBUG -> "$version ${strings.debugBuild}"
            BuildConfig.PRERELEASE -> "$version ${strings.prereleaseBuild}"
            else -> version
        }
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val selectedAlbum by viewModel.selectedAlbum.collectAsStateWithLifecycle()
    val breadcrumbStack by viewModel.breadcrumbStack.collectAsStateWithLifecycle()
    val rootAlbums by viewModel.rootAlbums.collectAsStateWithLifecycle()
    // Every visible album, root and nested, for the album search (which finds subfolders too).
    val allAlbumsFlat by viewModel.albumsState.collectAsStateWithLifecycle()
    val albumSort by viewModel.albumSort.collectAsStateWithLifecycle()
    val albumStorageFilter by viewModel.albumStorageFilter.collectAsStateWithLifecycle()
    // Every visible item, unfiltered; the picker uses it to tell which albums hold an accepted kind.
    val allMedia by viewModel.allMediaState.collectAsStateWithLifecycle()
    val selectionBytes by viewModel.selectionBytes.collectAsStateWithLifecycle()
    // Re-read whenever the selection changes, so the sheets show what is free right now. The StatFs
    // calls run off the main thread; the move sheets only need the map once they are opened.
    var freeByStorage by remember { mutableStateOf<Map<com.gallery.app.util.StorageKind, Long>>(emptyMap()) }
    LaunchedEffect(selectionBytes) {
        if (selectionBytes > 0L) {
            freeByStorage = withContext(Dispatchers.IO) { viewModel.freeByStorage() }
        }
    }

    // An images-only picker must not offer an album that holds only videos (and the other way round).
    // Album items only carry a count, so derive the allowed bucket ids from the media list; a parent
    // folder stays visible when a nested album inside it has an item of the requested kind.
    val pickAlbumIds = remember(pickRequest, allMedia, allAlbumsFlat) {
        val request = pickRequest ?: return@remember null
        if (request.images && request.videos) return@remember null
        val wantImages = request.images
        val matching = allMedia.asSequence()
            .filter { if (wantImages) !it.isVideo else it.isVideo }
            .map { it.bucketId }
            .filter { it.isNotBlank() }
            .toHashSet()
        val normalize = { path: String -> path.trimEnd('/', '\\').lowercase() }
        val byDirectory = allAlbumsFlat.associateBy { normalize(it.directoryPath) }
        val byBucket = allAlbumsFlat.associateBy { it.bucketId }
        val allowed = HashSet<String>(matching.size * 2)
        matching.forEach { bucketId ->
            allowed += bucketId
            var parent = byBucket[bucketId]?.let { normalize(it.parentDirectoryPath) }.orEmpty()
            var depth = 0
            while (parent.isNotBlank() && depth++ < 32) {
                val parentAlbum = byDirectory[parent] ?: break
                allowed += parentAlbum.bucketId
                parent = normalize(parentAlbum.parentDirectoryPath)
            }
        }
        allowed
    }

    val currentSubAlbums by viewModel.currentSubAlbums.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val isTrashOpen by viewModel.isTrashOpen.collectAsStateWithLifecycle()
    val selectedItemIndex by viewModel.selectedItemIndex.collectAsStateWithLifecycle()
    val detailSource by viewModel.detailSource.collectAsStateWithLifecycle()
    val columnCount by viewModel.columnCount.collectAsStateWithLifecycle()
    val albumMedia by viewModel.albumMediaState.collectAsStateWithLifecycle()
    val trashedMedia by viewModel.trashedMediaState.collectAsStateWithLifecycle()
    val favoriteMedia by viewModel.favoriteMediaState.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val albumColumns by viewModel.albumColumns.collectAsStateWithLifecycle()
    val subAlbumColumns by viewModel.subAlbumColumns.collectAsStateWithLifecycle()
    val loadedAlbumKey by viewModel.loadedAlbumKey.collectAsStateWithLifecycle()

    // Multi-Select and Hidden Albums state
    val isSelectionMode by viewModel.isSelectionMode.collectAsStateWithLifecycle()
    val selectedIds by viewModel.selectedIds.collectAsStateWithLifecycle()

    // Picker state. Single-select callers confirm from the preview; multi-select callers tick tiles
    // here, and the selection survives switching between Photos and Albums.
    val pickMultiple = pickRequest?.multiple == true
    val pickItems = remember(pickRequest) { mutableStateListOf<MediaItem>() }
    val pickSelectedIds = pickItems.mapTo(HashSet(pickItems.size)) { it.id }
    val togglePick: (MediaItem) -> Unit = { item ->
        val index = pickItems.indexOfFirst { it.id == item.id }
        if (index >= 0) pickItems.removeAt(index) else pickItems.add(item)
    }
    val confirmPick = { onConfirmPick(pickItems.toList()) }
    // Opening the collage page hides the grid under a full-screen overlay until it is closed or saved.
    var collageItems by remember { mutableStateOf<List<MediaItem>?>(null) }
    val isMoveSheetOpen by viewModel.isMoveSheetOpen.collectAsStateWithLifecycle()
    val hiddenAlbums by viewModel.hiddenAlbums.collectAsStateWithLifecycle()
    val graphicsQuality by viewModel.graphicsQuality.collectAsStateWithLifecycle()
    val videoSeekSeconds by viewModel.videoSeekSeconds.collectAsStateWithLifecycle()
    val deleteDirectly by viewModel.deleteDirectly.collectAsStateWithLifecycle()
    val moveProgress by viewModel.moveProgress.collectAsStateWithLifecycle()

    var isFavoritesOpen by remember { mutableStateOf(false) }
    // The settings hub, pushed from the ⋮ menu over the tabs.
    var isSettingsOpen by remember { mutableStateOf(false) }
    var showCreateAlbumFromMove by remember { mutableStateOf(false) }
    // The multi-selection delete waits in this dialog until the user confirms it.
    var showDeleteConfirm by remember { mutableStateOf(false) }
    // Android 11+ all-files access: optional, only requested from the explicit buttons.
    var allFilesAccess by remember { mutableStateOf(hasAllFilesAccess()) }
    // Mirrors the media permission so the prompt can enable Close even before the UI state updates.
    var mediaGranted by remember { mutableStateOf(hasMediaPermission(context)) }
    // Once the prompt has been shown it stays until the user closes it, even after granting access.
    var permissionScreenVisible by remember { mutableStateOf(false) }

    // Permission Launcher for media storage access
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        mediaGranted = hasMediaPermission(context)
        viewModel.updatePermissionState(mediaGranted)
    }

    // IntentSender Launcher for MediaStore Trash, Delete & Write requests
    val intentSenderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.onIntentSenderSuccess()
        } else {
            viewModel.onIntentSenderCancelled()
        }
    }

    // Listen for PendingIntents to launch Android authorization dialogs
    LaunchedEffect(Unit) {
        viewModel.pendingIntentSender.collect { pendingIntent ->
            val request = IntentSenderRequest.Builder(pendingIntent.intentSender).build()
            intentSenderLauncher.launch(request)
        }
    }

    // Listen for user feedback messages (Toasts)
    LaunchedEffect(Unit) {
        viewModel.userMessage.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    // Show the permission screen on first launch, but never open the system dialog by itself: the
    // screen has a button for that. Coming back from Settings is handled by the ON_RESUME observer.
    LaunchedEffect(Unit) {
        viewModel.updatePermissionState(hasMediaPermission(context))
    }

    // Check permissions on start and when resuming from settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val hasPerm = hasMediaPermission(context)
                mediaGranted = hasPerm
                viewModel.updatePermissionState(hasPerm)
                // A card may have been inserted or removed while the app was in the background.
                viewModel.refreshStorageVolumes()
                // Coming back from the all-files page in Settings updates the optional access state.
                allFilesAccess = hasAllFilesAccess()
                // Files other apps wrote past MediaStore (downloads, file managers) are indexed now
                // instead of whenever the system next gets round to it.
                if (hasPerm) viewModel.rescanMediaFolders()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val permissionRequired = uiState is GalleryUiState.PermissionRequired
    // Pin the prompt open while it is needed, and keep it open after granting so all-files access can
    // still be set. It only disappears through the Close button, which needs the media permission.
    LaunchedEffect(permissionRequired) {
        if (permissionRequired) permissionScreenVisible = true
    }

    if (permissionRequired || permissionScreenVisible) {
        PermissionScreen(
            onRequestPermission = {
                permissionLauncher.launch(getRequiredPermissions())
            },
            missingMedia = !mediaGranted,
            onOpenSettings = {
                context.startActivity(
                    Intent(
                        android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        android.net.Uri.fromParts("package", context.packageName, null)
                    )
                )
            },
            canManageAllFiles = canManageAllFiles(),
            hasAllFilesAccess = allFilesAccess,
            mediaGranted = mediaGranted,
            onRequestAllFilesAccess = { openAllFilesAccessSettings(context) },
            onClose = { if (mediaGranted) permissionScreenVisible = false }
        )
    } else {
        // Intercept back gesture if inside an album hierarchy
        if (breadcrumbStack.isNotEmpty() && selectedItemIndex == null && !isTrashOpen && !isFavoritesOpen && !isSelectionMode) {
            BackHandler {
                viewModel.popAlbumBreadcrumb()
            }
        } else if (pickRequest != null && selectedItemIndex == null) {
            // At the picker's root, back is the same as the cross: tell the caller nothing was picked.
            BackHandler { onCancelPick() }
        }

        // Return to Bilder tab on back press if on Alben or Menü
        if (selectedTab != GalleryTab.BILDER && !isTrashOpen && !isFavoritesOpen && !isSelectionMode && breadcrumbStack.isEmpty() && selectedItemIndex == null && pickRequest == null) {
            BackHandler {
                viewModel.selectTab(GalleryTab.BILDER)
            }
        }

        // Favoriten and Papierkorb are pushed over the main tabs instead of replacing them, so the tabs
        // (and their scroll positions) stay alive underneath while the push animates.
        val pushedScreen = when {
            isFavoritesOpen -> PushedScreen.FAVORITES
            isTrashOpen -> PushedScreen.TRASH
            isSettingsOpen -> PushedScreen.SETTINGS
            else -> null
        }
        val lastPushedScreen = remember { arrayOf(PushedScreen.FAVORITES) }
        if (pushedScreen != null) lastPushedScreen[0] = pushedScreen
        val pushProgress = animateFloatAsState(
            targetValue = if (pushedScreen != null) 1f else 0f,
            animationSpec = pushSpec(),
            label = "push_screen"
        )
        val pushStillVisible by remember { derivedStateOf { pushProgress.value > 0.001f } }

        Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pushTransition({ pushProgress.value }, isTop = false)
        ) {
            val isFullscreenViewer = selectedItemIndex != null
            val allItems = (uiState as? GalleryUiState.Success)?.items ?: emptyList()

            val tabTransition = remember { SwitchTransitionState(selectedTab) }
            val tabSpec = tabSwitchSpec()
            LaunchedEffect(selectedTab) { tabTransition.animateTo(selectedTab, tabSpec) }

            Box(modifier = Modifier.fillMaxSize()) {
                // Tab content draws edge-to-edge underneath the (floating) bottom bar, which blurs it.
                // Each screen reserves bottomBarContentPadding() so its last row scrolls clear of it.
                HazeSource(contentHaze, Modifier.fillMaxSize()) {
                    // All three tabs stay permanently composed (only cross-faded via alpha) instead
                    // of being torn down and rebuilt on every switch, which would destroy and recreate
                    // GalleryScreen's LazyGridState, gesture detectors and thumbnail pre-indexing.
                    GalleryTab.entries.forEach { tab ->
                        val isActiveTab = tab == selectedTab
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(if (isActiveTab) 1f else 0f)
                                .graphicsLayer {
                                    // Only the leaving and the arriving tab are visible during a switch;
                                    // they move apart in the direction of the tab order.
                                    val from = tabTransition.from
                                    val to = tabTransition.to
                                    val p = tabTransition.progress.value
                                    val direction = (GalleryTab.entries.indexOf(to) - GalleryTab.entries.indexOf(from)).sign.toFloat()
                                    when (tab) {
                                        to -> tabSwitchTransition((1f - p) * direction)
                                        from -> tabSwitchTransition(-p * direction)
                                        else -> alpha = 0f
                                    }
                                }
                        ) {
                            when (tab) {
                                GalleryTab.BILDER -> {
                                    val isLoading = uiState is GalleryUiState.Loading

                                    GalleryScreen(
                                        items = allItems,
                                        isLoading = isLoading,
                                        columnCount = columnCount,
                                        onZoomIn = { viewModel.zoomIn() },
                                        onZoomOut = { viewModel.zoomOut() },
                                        onItemClick = { _, index -> viewModel.openDetail(index, DetailSource.ALL) },
                                        selectedFilter = selectedFilter,
                                        onFilterSelected = { viewModel.selectFilter(it) },
                                        // Overlay detail integration:
                                        selectedDetailIndex = if (detailSource == DetailSource.ALL) selectedItemIndex else null,
                                        onCloseDetail = { viewModel.closeDetail() },
                                        onDetailIndexChanged = { viewModel.updateDetailIndex(it) },
                                        onTrashItem = { item -> viewModel.trashMedia(item) },
                                        onDeletePermanently = { item -> viewModel.deletePermanently(item) },
                                        onRenameItem = { item, newName -> viewModel.renameMedia(item, newName) },
                                        isFavorite = { id -> favoriteIds.contains(id) },
                                        onToggleFavorite = { id -> viewModel.toggleFavorite(id) },
                                        // Multi-selection integration:
                                        isSelectionMode = isSelectionMode,
                                        selectedIds = selectedIds,
                                        onStartSelection = { id -> viewModel.startSelection(id) },
                                        onEnterSelection = { viewModel.startSelection(null) },
                                        onToggleSelection = { id -> viewModel.toggleSelection(id) },
                                        onSetSelection = { id, sel -> viewModel.setItemSelection(id, sel) },
                                        onSetSelections = { ids, sel -> viewModel.setItemSelections(ids, sel) },
                                        onUpdateSelectedIds = { viewModel.setSelectedIds(it) },
                                        onSelectAll = { viewModel.selectAll(allItems) },
                                        onDeselectAll = { viewModel.deselectAll() },
                                        onClearSelection = { viewModel.clearSelection() },
                                        onMoveClick = { viewModel.openMoveSheet() },
                                        onDeleteSelected = { viewModel.trashSelectedMedia() },
                                        graphicsQuality = graphicsQuality,
                                        onOpenSettings = { isSettingsOpen = true },
                                        deleteDirectly = deleteDirectly,
                                        pickMode = pickRequest != null,
                                        pickMultiple = pickMultiple,
                                        pickSelectedIds = pickSelectedIds,
                                        onTogglePick = togglePick,
                                        onConfirmPick = confirmPick,
                                        onCancelPick = onCancelPick,
                                        onPickItem = onPick
                                    )
                                }

                                GalleryTab.ALBEN -> {
                                    AlbumsScreen(
                                        albums = if (breadcrumbStack.isNotEmpty()) currentSubAlbums else rootAlbums,
                                        rootAlbums = rootAlbums,
                                        loadedAlbumKey = loadedAlbumKey,
                                        albumColumns = albumColumns,
                                        onSetAlbumColumns = { viewModel.setAlbumColumns(it) },
                                        subAlbumColumns = subAlbumColumns,
                                        onSetSubAlbumColumns = { viewModel.setSubAlbumColumns(it) },
                                        onZoomIn = { viewModel.zoomIn() },
                                        onZoomOut = { viewModel.zoomOut() },
                                        onOpenRootAlbum = { album -> viewModel.openRootAlbum(album) },
                                        allAlbumsFlat = allAlbumsFlat,
                                        onJumpToAlbum = { album -> viewModel.jumpToAlbum(album) },
                                        onHideAlbums = { albums -> viewModel.hideAlbums(albums) },
                                        onMigrateAlbums = { albums, toSd -> viewModel.migrateAlbums(albums, toSd) },
                                        isSdCardAvailable = viewModel.isSdCardAvailable,
                                        graphicsQuality = graphicsQuality,
                                        onAlbumClick = { album -> viewModel.openAlbum(album) },
                                        onCreateAlbum = { name, onSdCard ->
                                            viewModel.createAlbum(name, onSdCard)
                                        },
                                        currentAlbum = selectedAlbum,
                                        breadcrumbs = breadcrumbStack,
                                        albumMedia = albumMedia,
                                        columnCount = columnCount,
                                        onBreadcrumbClick = { index -> viewModel.navigateToBreadcrumb(index) },
                                        onCreateSubAlbum = { parent, name -> viewModel.createSubAlbum(parent, name) },
                                        onMediaItemClick = { _, index -> viewModel.openDetail(index, DetailSource.ALBUM) },
                                        // Hidden albums integration:
                                        hiddenAlbums = hiddenAlbums,
                                        onHideAlbum = { album -> viewModel.hideAlbum(album) },
                                        onUnhideAlbum = { bucketId -> viewModel.unhideAlbum(bucketId) },
                                        // Album management actions:
                                        onRenameAlbum = { album, newName -> viewModel.renameAlbum(album, newName) },
                                        onDeleteAlbum = { album -> viewModel.deleteAlbum(album) },
                                        onMigrateAlbum = { album, toSdCard -> viewModel.migrateAlbum(album, toSdCard) },
                                        // Overlay detail integration:
                                        selectedDetailIndex = if (detailSource == DetailSource.ALBUM) selectedItemIndex else null,
                                        onCloseDetail = { viewModel.closeDetail() },
                                        onDetailIndexChanged = { viewModel.updateDetailIndex(it) },
                                        onTrashItem = { item -> viewModel.trashMedia(item) },
                                        onDeletePermanently = { item -> viewModel.deletePermanently(item) },
                                        onRenameItem = { item, newName -> viewModel.renameMedia(item, newName) },
                                        isFavorite = { id -> favoriteIds.contains(id) },
                                        onToggleFavorite = { id -> viewModel.toggleFavorite(id) },
                                        // Multi-selection inside an album:
                                        isSelectionMode = isSelectionMode,
                                        selectedIds = selectedIds,
                                        onStartSelection = { id -> viewModel.startSelection(id) },
                                        onToggleSelection = { id -> viewModel.toggleSelection(id) },
                                        onSetSelection = { id, sel -> viewModel.setItemSelection(id, sel) },
                                        onUpdateSelectedIds = { viewModel.setSelectedIds(it) },
                                        onSelectAll = { viewModel.selectAll(albumMedia) },
                                        onDeselectAll = { viewModel.deselectAll() },
                                        onClearSelection = { viewModel.clearSelection() },
                                        onEnterSelection = { viewModel.startSelection(null) },
                                        onOpenTrash = { viewModel.openTrash() },
                                        albumSort = albumSort,
                                        onSetAlbumSort = { viewModel.setAlbumSort(it) },
                                        onMoveAlbum = { album, steps, toTop -> viewModel.moveAlbum(album, steps, toTop) },
                                        onReorderAlbums = { viewModel.reorderAlbums(it) },
                                        externalKind = viewModel.externalTargetKind,
                                        storageFilter = albumStorageFilter,
                                        onSetStorageFilter = { viewModel.setAlbumStorageFilter(it) },
                                        albumBytes = { viewModel.albumBytes(it) },
                                        freeByStorage = freeByStorage,
                                        onOpenSettings = { isSettingsOpen = true },
                                        deleteDirectly = deleteDirectly,
                                        pickMode = pickRequest != null,
                                        pickMultiple = pickMultiple,
                                        pickSelectedIds = pickSelectedIds,
                                        pickImages = pickRequest?.images ?: true,
                                        pickVideos = pickRequest?.videos ?: true,
                                        pickAlbumIds = pickAlbumIds,
                                        onTogglePick = togglePick,
                                        onConfirmPick = confirmPick,
                                        onCancelPick = onCancelPick,
                                        onPickItem = onPick
                                    )
                                }
                            }
                        }
                    }
                }

                // Content fades softly into the background behind the bottom bar and the system
                // navigation area (sized to its inset, so it fits both 3-button and gesture navigation).
                BottomEdgeFade(
                    modifier = Modifier.align(Alignment.BottomCenter),
                    visible = !isFullscreenViewer
                )

                val barEnter = slideInVertically(animationSpec = qualityTween(graphicsQuality, 260), initialOffsetY = { it }) +
                    fadeIn(animationSpec = qualityTween(graphicsQuality, 200))
                // Opening a photo: the bar stays until the zooming photo has grown over it and then leaves
                // with the end of the zoom, instead of vanishing before the photo is fully open.
                val barExit = if (isFullscreenViewer) {
                    slideOutVertically(animationSpec = tween(260, delayMillis = 110, easing = FastOutSlowInEasing), targetOffsetY = { it }) +
                        fadeOut(animationSpec = tween(200, delayMillis = 150))
                } else {
                    slideOutVertically(animationSpec = qualityTween(graphicsQuality, 220), targetOffsetY = { it }) +
                        fadeOut(animationSpec = qualityTween(graphicsQuality, 160))
                }

                // One UI hides the tab bar inside an album.
                val oneUiPushedPage = selectedTab == GalleryTab.ALBEN && breadcrumbStack.isNotEmpty()
                AnimatedVisibility(
                    visible = !isFullscreenViewer && !isSelectionMode && !oneUiPushedPage,
                    enter = barEnter,
                    exit = barExit,
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    BottomNavigationBar(
                        currentTab = selectedTab,
                        onTabSelected = { tab -> viewModel.selectTab(tab) }
                    )
                }

                AnimatedVisibility(
                    visible = !isFullscreenViewer && isSelectionMode,
                    enter = barEnter,
                    exit = barExit,
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    val selectedMedia = remember(selectedIds, allItems, albumMedia) {
                        (allItems + albumMedia).distinctBy { it.id }
                            .filter { selectedIds.contains(it.id) }
                    }
                    // A collage is photos only: one video anywhere in the selection greys it out,
                    // even when enough images are selected.
                    val collageEnabled =
                        selectedMedia.size in 2..9 && selectedMedia.all { it.isImage }
                    SelectionActionBar(
                        selectedCount = selectedIds.size,
                        collageEnabled = collageEnabled,
                        onShare = {
                            val uris = (allItems + albumMedia).distinctBy { it.id }
                                .filter { selectedIds.contains(it.id) }
                                .map { it.uri }
                            if (uris.isNotEmpty()) {
                                val shareIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                                    type = "*/*"
                                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, strings.shareMedia))
                            }
                        },
                        onCollage = {
                            if (collageEnabled) collageItems = selectedMedia
                        },
                        onMove = { viewModel.openMoveSheet() },
                        onDelete = { showDeleteConfirm = true }
                    )
                }
            }

            // Collage takes over the window, like the photo editor does from the detail page.
            collageItems?.let { items ->
                OverlayWindow {
                    CollageEditorScreen(
                        items = items,
                        onSaved = onMediaEdited,
                        onClose = { collageItems = null }
                    )
                }
            }

            // Move to Album Bottom Sheet
            if (isMoveSheetOpen) {
                MoveToAlbumBottomSheet(
                    albums = rootAlbums,
                    allAlbums = allAlbumsFlat,
                    onDismiss = { viewModel.closeMoveSheet() },
                    onSelectAlbum = { targetAlbum -> viewModel.moveSelectedItems(targetAlbum) },
                    onCreateNewAlbum = { showCreateAlbumFromMove = true },
                    selectionCount = selectedIds.size,
                    selectionBytes = selectionBytes,
                    freeByStorage = freeByStorage
                )
            }

            // Create Album dialog triggered from move bottom sheet
            if (showCreateAlbumFromMove) {
                CreateAlbumDialog(
                    isSdCardAvailable = viewModel.isSdCardAvailable,
                    externalKind = viewModel.externalTargetKind,
                    freeByStorage = freeByStorage,
                    onDismiss = { showCreateAlbumFromMove = false },
                    onCreate = { name, onSdCard ->
                        showCreateAlbumFromMove = false
                        viewModel.createAlbumAndMove(name, onSdCard)
                    }
                )
            }
        }

        if (pushedScreen != null || pushStillVisible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pushTransition({ pushProgress.value }, isTop = true)
                    .screenBackground()
                    .blockTouchesBelow()
            ) {
                when (lastPushedScreen[0]) {
                    PushedScreen.FAVORITES -> FavoritesScreen(
                        favoriteItems = favoriteMedia,
                        onBack = { isFavoritesOpen = false },
                        onTrashItem = { item -> viewModel.trashMedia(item) },
                        onDeletePermanently = { item -> viewModel.deletePermanently(item) },
                        onRenameItem = { item, newName -> viewModel.renameMedia(item, newName) },
                        isFavorite = { id -> favoriteIds.contains(id) },
                        onToggleFavorite = { id -> viewModel.toggleFavorite(id) },
                        columnCount = 4,
                        deleteDirectly = deleteDirectly,
                        pickMode = pickRequest != null,
                        pickMultiple = pickMultiple,
                        pickSelectedIds = pickSelectedIds,
                        pickImages = pickRequest?.images ?: true,
                        pickVideos = pickRequest?.videos ?: true,
                        onTogglePick = togglePick,
                        onConfirmPick = confirmPick,
                        onPickItem = onPick,
                        onCancelPick = onCancelPick
                    )

                    PushedScreen.TRASH -> {
                        BackHandler(enabled = isTrashOpen) {
                            if (selectedItemIndex != null) {
                                viewModel.closeDetail()
                            } else {
                                viewModel.closeTrash()
                            }
                        }
                        val trashDetailIndex = remember { IntArray(1) }
                        if (detailSource == DetailSource.TRASH) selectedItemIndex?.let { trashDetailIndex[0] = it }

                        Box(modifier = Modifier.fillMaxSize()) {
                            TrashScreen(
                                trashedItems = trashedMedia,
                                onBack = { viewModel.closeTrash() },
                                onItemClick = { _, index -> viewModel.openDetail(index, DetailSource.TRASH) },
                                onRestoreAll = { viewModel.restoreAllTrash() },
                                onEmptyTrash = { viewModel.emptyTrash() },
                                onRestoreItems = { viewModel.restoreItems(it) },
                                onDeleteItems = { viewModel.deleteItemsPermanently(it) }
                            )
                            // TrashScreen draws its own bottom fade so the selection action bar stays
                            // above it, exactly like the album grids.

                            // A deleted item opens full size too, with only restore / delete permanently / details.
                            MediaZoomTransition(visible = selectedItemIndex != null && detailSource == DetailSource.TRASH) {
                                MediaDetailScreen(
                                    mediaList = trashedMedia,
                                    initialIndex = trashDetailIndex[0],
                                    onBack = { viewModel.closeDetail() },
                                    onTrashItem = {},
                                    onRenameItem = { _, _ -> },
                                    onPageChanged = { viewModel.updateDetailIndex(it) },
                                    trashMode = true,
                                    onRestoreItem = { item -> viewModel.restoreMedia(item) },
                                    onDeletePermanently = { item -> viewModel.deletePermanently(item) }
                                )
                            }
                        }
                    }

                    PushedScreen.SETTINGS -> {
                        BackHandler(enabled = isSettingsOpen && !isFavoritesOpen && !isTrashOpen) {
                            isSettingsOpen = false
                        }
                        val internalStorage = remember { viewModel.getInternalStorageSpace() }
                        val sdCardStorage = remember { viewModel.getSdCardStorageSpace() }
                        MenuScreen(
                            favoriteCount = favoriteMedia.size,
                            trashedCount = trashedMedia.size,
                            internalFreeBytes = internalStorage.freeBytes,
                            internalTotalBytes = internalStorage.totalBytes,
                            sdCardFreeBytes = sdCardStorage?.freeBytes,
                            sdCardTotalBytes = sdCardStorage?.totalBytes,
                            appVersionName = appVersionName,
                            graphicsQuality = graphicsQuality,
                            onSetGraphicsQuality = { viewModel.setGraphicsQuality(it) },
                            videoSeekSeconds = videoSeekSeconds,
                            onSetVideoSeekSeconds = { viewModel.setVideoSeekSeconds(it) },
                            deleteDirectly = deleteDirectly,
                            onSetDeleteDirectly = { viewModel.setDeleteDirectly(it) },
                            onOpenFavorites = { isFavoritesOpen = true },
                            onOpenTrash = { viewModel.openTrash() },
                            loadStorageStats = { viewModel.loadStorageStats() },
                            onEmptyTrash = { viewModel.emptyTrash() },
                            onOpenLibrary = {
                                isSettingsOpen = false
                                viewModel.selectTab(GalleryTab.BILDER)
                            },
                            onBack = { isSettingsOpen = false },
                            canManageAllFiles = canManageAllFiles(),
                            hasAllFilesAccess = allFilesAccess,
                            onRequestAllFilesAccess = { openAllFilesAccessSettings(context) }
                        )
                    }
                }
            }
        }
        }
    }

    // Deleting a selection asks first. Android's own MediaStore prompt is skipped when the app
    // already has all-files access, so the gallery needs its own confirmation either way.
    if (showDeleteConfirm) {
        ThemedDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = strings.deleteSelectedTitle,
            message = strings.deleteSelectedMessage(selectedIds.size, permanent = deleteDirectly),
            buttons = listOf(
                DialogButton(strings.cancel, DialogButtonStyle.Cancel) { showDeleteConfirm = false },
                DialogButton(strings.delete, DialogButtonStyle.Destructive) {
                    showDeleteConfirm = false
                    viewModel.trashSelectedMedia()
                }
            )
        )
    }

    // In-app progress dialog for media move / album migration, in One UI style.
    // Rendered outside the tab-dependent content so it stays visible regardless of the active tab.
    if (moveProgress.isMoving) {
        val palette = LocalAppTheme.current.palette
        ThemedDialog(
            onDismissRequest = { },
            title = strings.movingMediaTitle,
            dismissible = false
        ) {
            ThemedProgressBar(
                progress = if (moveProgress.total > 0) moveProgress.current.toFloat() / moveProgress.total.toFloat() else 0f,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = strings.progressOf(moveProgress.current, moveProgress.total),
                color = palette.textMuted,
                fontSize = 14.sp
            )
        }
    }
}

private fun getRequiredPermissions(): Array<String> {
    val media = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
        )
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO
        )
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    } else {
        // Android 10 still uses legacy storage, where writing needs its own permission.
        arrayOf(
            Manifest.permission.READ_EXTERNAL_STORAGE,
            Manifest.permission.WRITE_EXTERNAL_STORAGE
        )
    }
    // Where a photo was taken: without it Android strips the GPS tags, so the details never show the place.
    // Optional - the gallery works without it (hasMediaPermission does not ask for it).
    return media + Manifest.permission.ACCESS_MEDIA_LOCATION
}

private fun hasMediaPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) == PackageManager.PERMISSION_GRANTED
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED
    } else {
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED &&
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED)
    }
}

/** All-files access only exists from Android 11; Android 10 keeps the legacy write permission. */
private fun canManageAllFiles(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

private fun hasAllFilesAccess(): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && Environment.isExternalStorageManager()

/**
 * Opens Android's all-files access page for this app. Only called from an explicit on-screen button,
 * and falling back to the full list (then app details) if a vendor ROM doesn't offer the package page.
 */
private fun openAllFilesAccessSettings(context: Context) {
    if (!canManageAllFiles()) return
    val packageUri = android.net.Uri.fromParts("package", context.packageName, null)
    // ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION is the per-app toggle; the plain action shows the
    // full list on vendor ROMs that ignore the package URI.
    val appPage = Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, packageUri)
    val listPage = Intent(android.provider.Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
    runCatching { context.startActivity(appPage) }
        .recoverCatching { context.startActivity(listPage) }
        .onFailure {
            context.startActivity(
                Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri)
            )
        }
}
